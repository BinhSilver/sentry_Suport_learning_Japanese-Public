package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Progress;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface ProgressRepository extends JpaRepository<Progress, Integer> {
    
    Optional<Progress> findByUserAndLesson(User user, Lesson lesson);
    
    @Query("SELECT p FROM Progress p WHERE p.user.userID = :userId AND p.lesson.lessonID = :lessonId")
    Optional<Progress> findByUserIdAndLessonId(@Param("userId") Integer userId, @Param("lessonId") Integer lessonId);
    
    @Query("SELECT p FROM Progress p WHERE p.user.userID = :userId AND p.course.courseID = :courseId")
    List<Progress> findByUserIdAndCourseId(@Param("userId") Integer userId, @Param("courseId") Integer courseId);
    
    @Query("DELETE FROM Progress p WHERE p.lesson.lessonID = :lessonId")
    @org.springframework.data.jpa.repository.Modifying
    void deleteByLessonId(@Param("lessonId") Integer lessonId);
    
    @Query("DELETE FROM Progress p WHERE p.course.courseID = :courseId")
    @org.springframework.data.jpa.repository.Modifying
    void deleteByCourseId(@Param("courseId") Integer courseId);
}

