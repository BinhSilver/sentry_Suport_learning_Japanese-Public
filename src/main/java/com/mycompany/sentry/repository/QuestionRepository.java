package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Integer> {
    List<Question> findByQuiz_QuizID(Integer quizId);
    
    @Modifying
    @Query(value = "DELETE FROM Questions WHERE QuizID = :quizId", nativeQuery = true)
    void deleteByQuizId(@Param("quizId") Integer quizId);
}


