package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Integer> {
    @Query("SELECT COUNT(l) FROM Lesson l WHERE l.course.createdBy = :user")
    long countByCourseCreatedBy(@Param("user") User user);

    List<Lesson> findByCourse(Course course);
    
    // Pagination support for lessons by course
    Page<Lesson> findByCourse(Course course, Pageable pageable);
    
    // Count lessons for a course (using native query for reliability)
    @Query(value = "SELECT COUNT(*) FROM lessons WHERE CourseID = :courseId", nativeQuery = true)
    Long countByCourseId(@Param("courseId") Integer courseId);
}


