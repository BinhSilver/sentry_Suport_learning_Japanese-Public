package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Enrollment;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Integer> {
    Optional<Enrollment> findByUserAndCourse(User user, Course course);

    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END " +
           "FROM Enrollment e " +
           "WHERE e.user.userID = :studentId " +
           "AND e.course.createdBy.userID = :teacherId")
    boolean existsStudentEnrolledInTeacherCourse(@Param("studentId") Integer studentId,
                                                 @Param("teacherId") Integer teacherId);
    
    // Delete all enrollments for a course
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM Enrollment e WHERE e.course.courseID = :courseId")
    void deleteByCourse_CourseID(@Param("courseId") Integer courseId);
    
    // Count enrollments for a course
    @Query("SELECT COUNT(e) FROM Enrollment e WHERE e.course.courseID = :courseId")
    Long countByCourseId(@Param("courseId") Integer courseId);

    // Check if user is enrolled in a course
    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END " +
           "FROM Enrollment e WHERE e.user = :user AND e.course.courseID = :courseId")
    boolean isEnrolled(@Param("user") User user, @Param("courseId") Integer courseId);
    
    // Get all enrollments for a user with course and teacher info
    @Query("SELECT DISTINCT e FROM Enrollment e " +
           "LEFT JOIN FETCH e.course c " +
           "LEFT JOIN FETCH c.createdBy " +
           "WHERE e.user.userID = :userId " +
           "ORDER BY e.enrolledAt DESC")
    List<Enrollment> findAllByUserIdWithCourse(@Param("userId") Integer userId);
}


