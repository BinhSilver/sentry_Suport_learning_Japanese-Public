package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnswerRepository extends JpaRepository<Answer, Integer> {
    List<Answer> findByQuestion_QuestionID(Integer questionId);
    
    @Query("SELECT a FROM Answer a WHERE a.question.questionID IN :questionIds")
    List<Answer> findByQuestionIds(@Param("questionIds") List<Integer> questionIds);
    
    @Modifying
    @Query(value = "DELETE FROM Answers WHERE QuestionID IN (SELECT QuestionID FROM Questions WHERE QuizID = :quizId)", nativeQuery = true)
    void deleteByQuizId(@Param("quizId") Integer quizId);
}


