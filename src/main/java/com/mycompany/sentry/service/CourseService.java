package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.CourseBrowseDTO;
import com.mycompany.sentry.dto.CourseForm;
import com.mycompany.sentry.dto.CourseManagementDTO;
import com.mycompany.sentry.dto.CourseSearchDTO;
import com.mycompany.sentry.dto.FeedbackSummaryResponse;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.CourseRepository;
import com.mycompany.sentry.util.FileStorageUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.Arrays;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private com.mycompany.sentry.repository.FeedbackRepository feedbackRepository;

    @Autowired
    private com.mycompany.sentry.repository.UserRepository userRepository;

    @Autowired
    private AwsS3Service awsS3Service;

    @PostConstruct
    public void testCoursesInfo() {
        try {
            String coursesInfo = getCoursesInfoForAI();
            System.out.println("=== COURSES INFO ON STARTUP ===");
            System.out.println(coursesInfo);
            System.out.println("================================");
        } catch (Exception e) {
            System.out.println("Error testing courses info: " + e.getMessage());
        }
    }

    public List<Course> findVisibleCourses() {
        return courseRepository.findByIsHidden(false);
    }

    public List<Course> findAll() {
        return courseRepository.findAll();
    }

    public List<Course> findSuggestedCourses() {
        return courseRepository.findByIsSuggested(true);
    }

    public List<Course> findSuggestedAndVisibleCourses() {
        return courseRepository.findByIsHiddenAndIsSuggested(false, true);
    }

    public List<Course> findAllVisible() {
        return courseRepository.findByIsHiddenFalseOrderByCreatedAtDesc();
    }

    public List<Course> findSuggestedTop3() {
        return courseRepository.findTop3ByIsHiddenFalseAndIsSuggestedTrueOrderByCreatedAtDesc();
    }

    public List<Course> findTop3Visible() {
        return courseRepository.findTop3ByIsHiddenFalseOrderByCreatedAtDesc();
    }

    /**
     * Get top 3 courses sorted by Bayesian Rating
     * Bayesian Rating = (enrollmentCount * averageRating + PRIOR_WEIGHT * PRIOR_RATING) / (enrollmentCount + PRIOR_WEIGHT)
     */
    public List<Course> findTop3ByBayesianRating() {
        List<Course> courses = courseRepository.findByIsHidden(false);
        
        return courses.stream()
                .map(course -> {
                    Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
                    Long enrollmentCount = enrollmentRepository.countByCourseId(course.getCourseID());
                    
                    // Calculate Bayesian rating
                    if (averageRating == null) averageRating = 0.0;
                    if (enrollmentCount == null) enrollmentCount = 0L;
                    
                    final double PRIOR_WEIGHT = 5.0;
                    final double PRIOR_RATING = 3.0;
                    double bayesianRating = (enrollmentCount * averageRating + PRIOR_WEIGHT * PRIOR_RATING) 
                                          / (enrollmentCount + PRIOR_WEIGHT);
                    
                    // Store Bayesian rating in a temporary field (we'll use a wrapper)
                    return new Object[] { course, bayesianRating };
                })
                .sorted((a, b) -> Double.compare((Double) b[1], (Double) a[1]))
                .limit(3)
                .map(arr -> (Course) arr[0])
                .collect(Collectors.toList());
    }

    /**
     * Get top 3 courses as CourseBrowseDTO sorted by Bayesian Rating
     * Includes averageRating and enrollmentCount for display
     */
    public List<CourseBrowseDTO> findTop3ByBayesianRatingDTO() {
        List<Course> courses = courseRepository.findByIsHidden(false);
        
        return courses.stream()
                .map(course -> {
                    Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
                    Long enrollmentCount = enrollmentRepository.countByCourseId(course.getCourseID());
                    
                    String createdByName = course.getCreatedBy() != null ?
                        course.getCreatedBy().getFullName() : "Unknown";
                    
                    return new CourseBrowseDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getImageUrl(),
                        course.getCreatedAt(),
                        createdByName,
                        averageRating,
                        enrollmentCount
                    );
                })
                .sorted((a, b) -> Double.compare(
                    b.getBayesianRating() != null ? b.getBayesianRating() : 0.0,
                    a.getBayesianRating() != null ? a.getBayesianRating() : 0.0
                ))
                .limit(3)
                .collect(Collectors.toList());
    }

    /**
     * Convert suggested top 3 courses to CourseBrowseDTO
     */
    public List<CourseBrowseDTO> findSuggestedTop3AsDTO() {
        List<Course> courses = findSuggestedTop3();
        if (courses == null || courses.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        
        return courses.stream()
                .map(course -> {
                    Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
                    Long enrollmentCount = enrollmentRepository.countByCourseId(course.getCourseID());
                    String createdByName = course.getCreatedBy() != null ?
                        course.getCreatedBy().getFullName() : "Unknown";
                    return new CourseBrowseDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getImageUrl(),
                        course.getCreatedAt(),
                        createdByName,
                        averageRating,
                        enrollmentCount
                    );
                })
                .limit(3)
                .collect(Collectors.toList());
    }

    /**
     * Convert top 3 visible courses to CourseBrowseDTO
     */
    public List<CourseBrowseDTO> findTop3VisibleAsDTO() {
        List<Course> courses = findTop3Visible();
        if (courses == null || courses.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        
        return courses.stream()
                .map(course -> {
                    Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
                    Long enrollmentCount = enrollmentRepository.countByCourseId(course.getCourseID());
                    String createdByName = course.getCreatedBy() != null ?
                        course.getCreatedBy().getFullName() : "Unknown";
                    return new CourseBrowseDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getImageUrl(),
                        course.getCreatedAt(),
                        createdByName,
                        averageRating,
                        enrollmentCount
                    );
                })
                .limit(3)
                .collect(Collectors.toList());
    }

    @SuppressWarnings("null")
    public Optional<Course> findById(Integer id) {
        return courseRepository.findById(id);
    }

    public List<Course> searchCourses(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return findAll();
        }
        return courseRepository.searchByTitleContainingIgnoreCase(keyword);
    }

    @SuppressWarnings("null")
    @Transactional(readOnly = true)
    public Optional<Course> findByIdWithCreatedBy(Integer id) {
        return courseRepository.findByIdWithCreatedBy(id);
    }

    // ========= CREATE COURSE (MAIN VERSION) =========
    @Transactional
    public Course create(CourseForm form, MultipartFile imageFile, User createdBy) {
        Course c = new Course();
        c.setTitle(form.getTitle());
        c.setDescription(form.getDescription());
        c.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));
        c.setIsSuggested(Boolean.TRUE.equals(form.getIsSuggested()));
        c.setCreatedBy(createdBy);

        // Upload image to S3
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String s3Url = awsS3Service.uploadCourseImage(imageFile);
                c.setImageUrl(s3Url);
            } catch (Exception e) {
                throw new RuntimeException("Error uploading image to S3: " + e.getMessage(), e);
            }
        } else if (form.getImageUrl() != null && !form.getImageUrl().isEmpty()) {
            c.setImageUrl(form.getImageUrl());
        } else {
            // Set default image if no image provided
            c.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/a.jpg");
        }

        return courseRepository.save(c);
    }

    // ========= CREATE OVERLOAD (TỪ STASH) =========
    @Transactional
    public Course create(CourseForm form) {
        return create(form, null, null);
    }

    // ========= SEARCH VISIBLE COURSES (TỪ HEAD) =========
    public List<CourseSearchDTO> searchVisibleCourses(String keyword) {
        List<Course> courses;

        if (keyword == null || keyword.isEmpty()) {
            courses = findVisibleCourses();
        } else {
            courses = courseRepository.searchVisibleByTitleContainingIgnoreCase(keyword);
        }

        return courses.stream()
                .map(course -> new CourseSearchDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getIsHidden(),
                        course.getIsSuggested(),
                        course.getCreatedAt(),
                        course.getImageUrl()
                ))
                .collect(Collectors.toList());
    }

    // ========= UPDATE =========
    @Transactional
    public Course update(Integer id, CourseForm form) {
        return update(id, form, null);
    }

    @Transactional
    public Course update(Integer id, CourseForm form, MultipartFile imageFile) {
        Course c = courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        c.setTitle(form.getTitle());
        c.setDescription(form.getDescription());
        c.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));
        c.setIsSuggested(Boolean.TRUE.equals(form.getIsSuggested()));

        // Handle new image - upload to S3
        if (imageFile != null && !imageFile.isEmpty()) {
            // Delete old S3 image if exists (but not default image)
            if (c.getImageUrl() != null 
                && c.getImageUrl().contains("s3.") 
                && !c.getImageUrl().contains("/course/a.jpg")) {
                System.out.println("Deleting old course image from S3: " + c.getImageUrl());
                awsS3Service.deleteFileByUrl(c.getImageUrl());
            }
            
            try {
                String s3Url = awsS3Service.uploadCourseImage(imageFile);
                c.setImageUrl(s3Url);
            } catch (Exception e) {
                throw new RuntimeException("Error uploading image to S3: " + e.getMessage(), e);
            }

        } else if (form.getImageUrl() != null && !form.getImageUrl().trim().isEmpty()) {
            // Only update imageUrl if form has a non-empty URL
            c.setImageUrl(form.getImageUrl());
        }
        // If no new image and no URL provided, keep existing imageUrl
        // Only set default if imageUrl is null or empty
        if (c.getImageUrl() == null || c.getImageUrl().trim().isEmpty()) {
            c.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/a.jpg");
        }

        return courseRepository.save(c);
    }

    @Autowired
    private com.mycompany.sentry.repository.EnrollmentRepository enrollmentRepository;
    
    @Autowired
    private com.mycompany.sentry.repository.LessonRepository lessonRepository;
    
    @Autowired
    private com.mycompany.sentry.repository.QuizRepository quizRepository;
    
    @Autowired
    private com.mycompany.sentry.repository.UserAnswerRepository userAnswerRepository;
    
    @Autowired
    private com.mycompany.sentry.repository.ProgressRepository progressRepository;
    
    @Transactional
    public void delete(Integer id) {
        System.out.println("=== CourseService.delete() ===");
        System.out.println("Deleting course ID: " + id);
        
        try {
            Course course = courseRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));
            
            System.out.println("Course found: " + course.getTitle());
            
            // Delete Progress first (to avoid foreign key constraint)
            System.out.println("Deleting progress...");
            progressRepository.deleteByCourseId(id);
            System.out.println("Progress deleted");
            
            // Delete enrollments (to avoid foreign key constraint)
            System.out.println("Deleting enrollments...");
            enrollmentRepository.deleteByCourse_CourseID(id);
            System.out.println("Enrollments deleted");
            
            // Delete UserAnswers for all quizzes in all lessons of this course
            System.out.println("Deleting UserAnswers and lesson folders from S3...");
            List<com.mycompany.sentry.entity.Lesson> lessons = lessonRepository.findByCourse(course);
            for (com.mycompany.sentry.entity.Lesson lesson : lessons) {
                List<com.mycompany.sentry.entity.Quiz> quizzes = quizRepository.findByLesson_LessonID(lesson.getLessonID());
                for (com.mycompany.sentry.entity.Quiz quiz : quizzes) {
                    userAnswerRepository.deleteByQuizId(quiz.getQuizID());
                }
                
                // Delete entire lesson folder from S3 (course/lesson/{lessonId}/)
                System.out.println("Deleting lesson folder from S3 for lesson ID: " + lesson.getLessonID());
                awsS3Service.deleteLessonFolder(lesson.getLessonID());
            }
            System.out.println("UserAnswers and lesson folders deleted");
            
            // Delete course thumbnail from S3
            if (course.getImageUrl() != null && course.getImageUrl().contains("s3.")) {
                System.out.println("Deleting course image from S3: " + course.getImageUrl());
                awsS3Service.deleteFileByUrl(course.getImageUrl());
            }
            
            System.out.println("Deleting course from database...");
            courseRepository.deleteById(id);
            System.out.println("✅ Course deleted successfully");
            
        } catch (Exception e) {
            System.err.println("❌ Error in CourseService.delete():");
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to delete course", e);
        }
    }

    // ========= ADMIN FILTER =========
    public Page<CourseManagementDTO> findCoursesWithFilters(String search, String visibility, String suggestion, Pageable pageable) {
        List<Course> courses = courseRepository.findAll();

        List<Course> filteredCourses = courses.stream()
                .filter(course -> {
                    if (search != null && !search.trim().isEmpty()) {
                        String s = search.toLowerCase();
                        boolean matchTitle = course.getTitle() != null && course.getTitle().toLowerCase().contains(s);
                        boolean matchDesc = course.getDescription() != null && course.getDescription().toLowerCase().contains(s);
                        if (!matchTitle && !matchDesc) return false;
                    }

                    if (!"All Visibility".equals(visibility)) {
                        if ("Hidden".equals(visibility) && !Boolean.TRUE.equals(course.getIsHidden())) return false;
                        if ("Visible".equals(visibility) && Boolean.TRUE.equals(course.getIsHidden())) return false;
                    }

                    if (!"All Suggestions".equals(suggestion)) {
                        if ("Suggested".equals(suggestion) && !Boolean.TRUE.equals(course.getIsSuggested())) return false;
                        if ("Normal".equals(suggestion) && Boolean.TRUE.equals(course.getIsSuggested())) return false;
                    }

                    return true;
                })
                .collect(Collectors.toList());

        List<CourseManagementDTO> dtos = filteredCourses.stream()
                .map(course -> new CourseManagementDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getIsHidden(),
                        course.getIsSuggested(),
                        course.getCreatedAt(),
                        course.getImageUrl(),
                        course.getCreatedBy() != null ? course.getCreatedBy().getFullName() : "N/A"
                ))
                .collect(Collectors.toList());

        int total = dtos.size();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), total);
        List<CourseManagementDTO> pageContent = (start >= total ? List.of() : dtos.subList(start, end));

        return new PageImpl<>(pageContent, pageable, total);
    }

    // ========= TOGGLE HIDDEN / SUGGESTED =========
    @Transactional
    public boolean toggleCourseVisibility(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsHidden(!Boolean.TRUE.equals(course.getIsHidden()));
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public boolean toggleCourseSuggestion(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsSuggested(!Boolean.TRUE.equals(course.getIsSuggested()));
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public boolean hideCourse(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsHidden(true);
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public boolean showCourse(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsHidden(false);
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public boolean suggestCourse(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsSuggested(true);
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public boolean unsuggestCourse(Integer courseId) {
        return courseRepository.findById(courseId)
                .map(course -> {
                    course.setIsSuggested(false);
                    courseRepository.save(course);
                    return true;
                })
                .orElse(false);
    }

    /**
     * Lấy thông tin các khóa học dạng text để đưa vào AI system prompt
     */
    public String getCoursesInfoForAI() {
        List<Course> courses = findAllVisible(); // Chỉ lấy courses đang hiển thị
        System.out.println("=== FOUND " + courses.size() + " VISIBLE COURSES ===");

        if (courses.isEmpty()) {
            return "Hiện tại chưa có khóa học nào.";
        }

        StringBuilder info = new StringBuilder();
        info.append("Danh sách khóa học có sẵn:\n");

        for (int i = 0; i < courses.size(); i++) {
            Course course = courses.get(i);

            // Lấy thông tin teacher
            String teacherName = "Chưa xác định";
            if (course.getCreatedBy() != null && course.getCreatedBy().getFullName() != null) {
                teacherName = course.getCreatedBy().getFullName();
            }

            // Lấy thông tin rating
            String ratingInfo = "Chưa có đánh giá";
            try {
                FeedbackSummaryResponse feedbackSummary = feedbackService.getCourseFeedbackSummary(course.getCourseID());
                if (feedbackSummary != null && feedbackSummary.getTotalFeedbacks() > 0) {
                    ratingInfo = String.format("%.1f sao (%d đánh giá)",
                        feedbackSummary.getAverageRating(),
                        feedbackSummary.getTotalFeedbacks().intValue());
                }
            } catch (Exception e) {
                System.out.println("Error getting feedback for course " + course.getCourseID() + ": " + e.getMessage());
            }

            info.append(String.format("%d. %s\n", i + 1, course.getTitle()));
            info.append(String.format("   Giáo viên: %s\n", teacherName));
            info.append(String.format("   Mô tả: %s\n",
                course.getDescription() != null ? course.getDescription() : "Không có mô tả"));
            info.append(String.format("   Số bài học: %d\n",
                course.getLessons() != null ? course.getLessons().size() : 0));
            info.append(String.format("   Đánh giá: %s\n", ratingInfo));
            info.append(String.format("   Được đề xuất: %s\n",
                course.getIsSuggested() ? "Có" : "Không"));
            info.append("\n");
        }

        return info.toString();
    }

    /**
     * Get courses for browse page with sorting options
     */
    public List<CourseBrowseDTO> findCoursesForBrowse(String sortBy, boolean ascending) {
        List<Course> courses = courseRepository.findByIsHidden(false);

        return courses.stream()
                .map(course -> {
                    Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
                    Long enrollmentCount = enrollmentRepository.countByCourseId(course.getCourseID());

                    String createdByName = course.getCreatedBy() != null ?
                        course.getCreatedBy().getFullName() : "Unknown";

                    return new CourseBrowseDTO(
                        course.getCourseID(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getImageUrl(),
                        course.getCreatedAt(),
                        createdByName,
                        averageRating,
                        enrollmentCount
                    );
                })
                .sorted((a, b) -> {
                    int comparison = 0;
                    switch (sortBy != null ? sortBy.toLowerCase() : "newest") {
                        case "bayesian":
                            comparison = Double.compare(
                                b.getBayesianRating() != null ? b.getBayesianRating() : 0.0,
                                a.getBayesianRating() != null ? a.getBayesianRating() : 0.0
                            );
                            break;
                        case "rating":
                            comparison = Double.compare(
                                b.getAverageRating() != null ? b.getAverageRating() : 0.0,
                                a.getAverageRating() != null ? a.getAverageRating() : 0.0
                            );
                            break;
                        case "students":
                            comparison = Long.compare(
                                b.getEnrollmentCount() != null ? b.getEnrollmentCount() : 0L,
                                a.getEnrollmentCount() != null ? a.getEnrollmentCount() : 0L
                            );
                            break;
                        case "newest":
                        default:
                            comparison = b.getCreatedAt().compareTo(a.getCreatedAt());
                            break;
                    }

                    return ascending ? -comparison : comparison;
                })
                .collect(Collectors.toList());
    }

    /**
     * Populate test data for browse functionality testing
     */
    @Transactional
    public void populateTestData() {
        // Check if test data already exists
        if (courseRepository.count() > 3) {
            System.out.println("Test data already exists, skipping population");
            return;
        }

        System.out.println("Populating test data...");

        // Add additional courses
        Course course1 = new Course();
        course1.setTitle("Tiếng Nhật N5 - Cơ bản");
        course1.setDescription("Khóa học nền tảng cho người mới bắt đầu học tiếng Nhật JLPT N5");
        course1.setIsHidden(false);
        course1.setIsSuggested(true);
        course1.setCreatedAt(LocalDateTime.of(2025, 1, 15, 10, 0));
        course1.setCreatedBy(getUserById(4L));
        course1.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n5-basic.jpg");

        Course course2 = new Course();
        course2.setTitle("Ngữ pháp JLPT N4");
        course2.setDescription("Hệ thống ngữ pháp N4 đầy đủ với ví dụ thực tế");
        course2.setIsHidden(false);
        course2.setIsSuggested(false);
        course2.setCreatedAt(LocalDateTime.of(2025, 1, 20, 14, 30));
        course2.setCreatedBy(getUserById(4L));
        course2.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n4-grammar.jpg");

        Course course3 = new Course();
        course3.setTitle("Từ vựng JLPT N3");
        course3.setDescription("Mở rộng vốn từ vựng N3 với 1500 từ vựng thiết yếu");
        course3.setIsHidden(false);
        course3.setIsSuggested(true);
        course3.setCreatedAt(LocalDateTime.of(2025, 2, 1, 9, 15));
        course3.setCreatedBy(getUserById(4L));
        course3.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n3-vocab.jpg");

        Course course4 = new Course();
        course4.setTitle("Kanji JLPT N4");
        course4.setDescription("150 kanji N4 với cách viết và cách đọc chi tiết");
        course4.setIsHidden(false);
        course4.setIsSuggested(false);
        course4.setCreatedAt(LocalDateTime.of(2025, 2, 10, 16, 45));
        course4.setCreatedBy(getUserById(4L));
        course4.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/n4-kanji.jpg");

        Course course5 = new Course();
        course5.setTitle("Tiếng Nhật hội thoại");
        course5.setDescription("Khóa học hội thoại thực tế cho du lịch và công việc");
        course5.setIsHidden(false);
        course5.setIsSuggested(true);
        course5.setCreatedAt(LocalDateTime.of(2025, 3, 1, 13, 10));
        course5.setCreatedBy(getUserById(4L));
        course5.setImageUrl("https://sentry-ojt.s3.ap-southeast-1.amazonaws.com/course/conversation.jpg");

        List<Course> testCourses = Arrays.asList(course1, course2, course3, course4, course5);

        List<Course> savedCourses = courseRepository.saveAll(testCourses);
        System.out.println("Added " + savedCourses.size() + " test courses");

        // Add enrollments and feedbacks would be added here in a full implementation
        System.out.println("Test data population completed");
    }

    private User getUserById(Long userId) {
        return userRepository.findById(Math.toIntExact(userId)).orElse(null);
    }
}