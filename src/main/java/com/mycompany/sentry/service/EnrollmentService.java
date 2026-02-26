package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.EnrolledCourseDTO;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Enrollment;
import com.mycompany.sentry.entity.Progress;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.CourseRepository;
import com.mycompany.sentry.repository.EnrollmentRepository;
import com.mycompany.sentry.repository.ProgressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class EnrollmentService {

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private ProgressRepository progressRepository;
    
    @Autowired
    private ProgressService progressService;

    @Transactional
    @SuppressWarnings("null")
    public Enrollment enroll(User user, Integer courseId) {
        Integer id = courseId;
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        return enrollmentRepository.findByUserAndCourse(user, course)
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setUser(user);
                    e.setCourse(course);
                    return enrollmentRepository.save(e);
                });
    }

    @Transactional
    public void unenroll(User user, Integer courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        enrollmentRepository.findByUserAndCourse(user, course)
                .ifPresent(enrollmentRepository::delete);
    }

    public boolean isEnrolled(User user, Integer courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        return enrollmentRepository.findByUserAndCourse(user, course).isPresent();
    }

    /**
     * Get all enrolled courses for a user with progress information
     */
    public List<EnrolledCourseDTO> getEnrolledCoursesWithProgress(Integer userId) {
        System.out.println("=== ENROLLMENT SERVICE: START - Getting courses for userId=" + userId);
        
        List<Enrollment> enrollments = enrollmentRepository.findAllByUserIdWithCourse(userId);
        
        System.out.println("=== ENROLLMENT SERVICE: Found " + enrollments.size() + " enrollments from repository (before distinct)");
        enrollments.forEach(e -> {
            System.out.println("  - EnrollmentID: " + e.getEnrollmentID() + 
                             ", CourseID: " + e.getCourse().getCourseID() + 
                             ", Title: " + e.getCourse().getTitle() +
                             ", EnrolledAt: " + e.getEnrolledAt());
        });
        
        // Remove duplicates by EnrollmentID (Hibernate JOIN FETCH can cause duplicates)
        List<Enrollment> distinctEnrollments = enrollments.stream()
                .collect(Collectors.toMap(
                    Enrollment::getEnrollmentID,
                    e -> e,
                    (existing, replacement) -> existing
                ))
                .values()
                .stream()
                .collect(Collectors.toList());
        
        System.out.println("=== ENROLLMENT SERVICE: After removing duplicates - " + distinctEnrollments.size() + " unique enrollments");
        
        List<EnrolledCourseDTO> result = distinctEnrollments.stream().map(enrollment -> {
            Course course = enrollment.getCourse();
            
            // Get total lessons count
            int totalLessons = course.getLessons() != null ? course.getLessons().size() : 0;
            System.out.println("    CourseID=" + course.getCourseID() + " has " + totalLessons + " lessons");
            
            // Get all lessons for this course
            List<com.mycompany.sentry.entity.Lesson> allLessons = course.getLessons();
            
            // Use ProgressService to calculate course progress (same logic as Course Detail page)
            com.mycompany.sentry.entity.User user = new com.mycompany.sentry.entity.User();
            user.setUserID(userId);
            
            ProgressService.CourseProgressInfo progressInfo = 
                progressService.getCourseProgressInfo(user, course, allLessons);
            
            int completionPercent = progressInfo.progressPercent;
            int completedLessons = progressInfo.completedLessons;
            
            System.out.println("    Completed lessons: " + completedLessons + "/" + totalLessons);
            System.out.println("    Overall completion: " + completionPercent + "%");
            
            // Check if course is completed
            boolean isCompleted = totalLessons > 0 && completedLessons >= totalLessons;
            
            // Get teacher info
            User teacher = course.getCreatedBy();
            String teacherName = teacher != null ? teacher.getFullName() : "Unknown";
            String teacherAvatar = teacher != null ? teacher.getAvatar() : null;
            
            EnrolledCourseDTO dto = new EnrolledCourseDTO(
                    course.getCourseID(),
                    course.getTitle(),
                    course.getDescription(),
                    course.getImageUrl(),
                    teacherName,
                    teacherAvatar,
                    totalLessons,
                    completedLessons,
                    completionPercent,
                    enrollment.getEnrolledAt(),
                    isCompleted
            );
            
            System.out.println("  -> Created DTO: CourseID=" + dto.getCourseId() + 
                             ", Title=" + dto.getTitle() + 
                             ", Progress=" + dto.getCompletionPercent() + "%");
            
            return dto;
        }).collect(Collectors.toList());
        
        System.out.println("=== ENROLLMENT SERVICE: END - Returning " + result.size() + " DTOs");
        return result;
    }
}
