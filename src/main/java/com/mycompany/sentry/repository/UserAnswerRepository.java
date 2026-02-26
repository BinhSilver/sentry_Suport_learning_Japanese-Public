package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.UserAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserAnswerRepository extends JpaRepository<UserAnswer, Integer> {
    List<UserAnswer> findByUser_UserID(Integer userId);
    List<UserAnswer> findByQuestion_QuestionID(Integer questionId);
    List<UserAnswer> findByUser_UserIDAndQuestion_Quiz_QuizID(Integer userId, Integer quizId);
    List<UserAnswer> findByUser_UserIDAndQuestion_QuestionID(Integer userId, Integer questionId);
    
    // Xóa tất cả UserAnswer theo QuizID (thông qua Question)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Query(value = "DELETE ua FROM UserAnswer ua INNER JOIN Questions q ON ua.QuestionID = q.QuestionID WHERE q.QuizID = :quizId", nativeQuery = true)
    void deleteByQuizId(@org.springframework.data.repository.query.Param("quizId") Integer quizId);
    
    // Xóa tất cả UserAnswer theo QuestionID
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Query(value = "DELETE FROM UserAnswer WHERE QuestionID = :questionId", nativeQuery = true)
    void deleteByQuestionId(@org.springframework.data.repository.query.Param("questionId") Integer questionId);
    
    // Lấy tất cả thời gian submit khác nhau của user cho quiz (để xác định các lần attempt)
    @Query("SELECT DISTINCT ua.takenAt FROM UserAnswer ua " +
           "WHERE ua.user.userID = :userId " +
           "AND ua.question.quiz.quizID = :quizId " +
           "ORDER BY ua.takenAt DESC")
    List<LocalDateTime> findDistinctAttemptTimes(@Param("userId") Integer userId, 
                                               @Param("quizId") Integer quizId);
    
    // Lấy tất cả UserAnswer của một lần submit cụ thể (theo takenAt)
    @Query("SELECT ua FROM UserAnswer ua " +
           "WHERE ua.user.userID = :userId " +
           "AND ua.question.quiz.quizID = :quizId " +
           "AND ua.takenAt = :attemptTime")
    List<UserAnswer> findByUserAndQuizAndAttemptTime(@Param("userId") Integer userId,
                                                    @Param("quizId") Integer quizId,
                                                    @Param("attemptTime") LocalDateTime attemptTime);
    
    // Xóa tất cả UserAnswer của user cho quiz (để reset attempts)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("DELETE FROM UserAnswer ua " +
           "WHERE ua.user.userID = :userId " +
           "AND ua.question.quiz.quizID = :quizId")
    void deleteByUserAndQuiz(@Param("userId") Integer userId, @Param("quizId") Integer quizId);
    
    // Lấy UserAnswer của attempt mới nhất (theo TakenAt DESC)
    @Query("SELECT ua FROM UserAnswer ua " +
           "WHERE ua.user.userID = :userId " +
           "AND ua.question.quiz.quizID = :quizId " +
           "AND ua.takenAt = (SELECT MAX(ua2.takenAt) FROM UserAnswer ua2 " +
           "                   WHERE ua2.user.userID = :userId " +
           "                   AND ua2.question.quiz.quizID = :quizId)")
    List<UserAnswer> findLatestAttemptAnswers(@Param("userId") Integer userId, @Param("quizId") Integer quizId);
}

