package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Integer> {
    List<Quiz> findByLesson_LessonID(Integer lessonId);
    
    @Query("SELECT DISTINCT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.quizID = :quizId")
    Optional<Quiz> findByIdWithQuestions(@Param("quizId") Integer quizId);
    
    @Query("SELECT DISTINCT q FROM Quiz q LEFT JOIN FETCH q.questions WHERE q.lesson.lessonID = :lessonId")
    List<Quiz> findByLessonIdWithQuestions(@Param("lessonId") Integer lessonId);

    @Query("SELECT COUNT(q) FROM Quiz q WHERE q.lesson.course.createdBy = :user")
    long countByLessonCourseCreatedBy(@Param("user") User user);
    
    // Count quizzes for a course
    @Query("SELECT COUNT(q) FROM Quiz q WHERE q.lesson.course.courseID = :courseId")
    Long countByCourseId(@Param("courseId") Integer courseId);

}


