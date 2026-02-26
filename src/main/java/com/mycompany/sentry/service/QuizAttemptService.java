package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.UserAnswer;
import com.mycompany.sentry.repository.UserAnswerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service để tracking quiz attempts và kiểm tra lock status
 * Sử dụng bảng UserAnswer hiện có để track attempts
 */
@Service
public class QuizAttemptService {
    
    @Autowired
    private UserAnswerRepository userAnswerRepository;
    
    @Autowired
    private AnswerService answerService;
    
    private static final int MAX_FAILED_ATTEMPTS = 2;
    private static final double PASSING_SCORE = 70.0;
    
    /**
     * Helper method: Parse AnswerID từ UserAnswer.userAnswer
     */
    private Integer parseAnswerIdFromUserAnswer(String userAnswer) {
        if (userAnswer == null || userAnswer.isEmpty()) {
            return null;
        }
        if (userAnswer.startsWith("ANSWER_ID:")) {
            try {
                return Integer.parseInt(userAnswer.substring("ANSWER_ID:".length()));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
    
    /**
     * Helper method: Kiểm tra đáp án có đúng không
     */
    private boolean isAnswerCorrect(UserAnswer userAnswer, List<Answer> correctAnswers) {
        if (userAnswer == null || userAnswer.getUserAnswer() == null) {
            return false;
        }
        
        String userAnswerText = userAnswer.getUserAnswer();
        
        if ("UNANSWERED".equals(userAnswerText)) {
            return false;
        }
        
        Integer userAnswerId = parseAnswerIdFromUserAnswer(userAnswerText);
        
        if (userAnswerId != null) {
            return correctAnswers.stream()
                    .anyMatch(ans -> ans.getAnswerID().equals(userAnswerId));
        } else {
            return correctAnswers.stream()
                    .anyMatch(ans -> ans.getAnswerText().equals(userAnswerText));
        }
    }
    
    /**
     * Tính score cho một attempt cụ thể (dựa trên TakenAt)
     */
    @Transactional(readOnly = true)
    private Double calculateScoreForAttempt(List<UserAnswer> attemptAnswers) {
        if (attemptAnswers == null || attemptAnswers.isEmpty()) {
            return 0.0;
        }
        
        // Batch load tất cả questionIds
        List<Integer> questionIds = attemptAnswers.stream()
                .map(ua -> ua.getQuestion().getQuestionID())
                .distinct()
                .collect(Collectors.toList());
        
        // Batch load tất cả correct answers cho các questions
        Map<Integer, List<Answer>> correctAnswersMap = answerService.getAnswersByQuestionIds(questionIds)
                .entrySet().stream()
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> entry.getValue().stream()
                            .filter(Answer::getIsCorrect)
                            .collect(Collectors.toList())
                ));
        
        int correctCount = 0;
        int totalQuestions = attemptAnswers.size();
        
        for (UserAnswer userAnswer : attemptAnswers) {
            Integer questionId = userAnswer.getQuestion().getQuestionID();
            List<Answer> correctAnswers = correctAnswersMap.getOrDefault(questionId, List.of());
            
            boolean isCorrect = isAnswerCorrect(userAnswer, correctAnswers);
            if (isCorrect) {
                correctCount++;
            }
        }
        
        return (double) correctCount / totalQuestions * 100;
    }
    
    /**
     * Đếm số lần làm sai (score < 70%) của user cho quiz
     */
    @Transactional(readOnly = true)
    public long getFailedAttemptCount(Integer userId, Integer quizId) {
        // Lấy tất cả thời gian submit khác nhau (các attempts)
        List<LocalDateTime> attemptTimes = userAnswerRepository.findDistinctAttemptTimes(userId, quizId);
        
        if (attemptTimes.isEmpty()) {
            return 0;
        }
        
        long failedCount = 0;
        
        // Với mỗi attempt, tính score và kiểm tra
        for (LocalDateTime attemptTime : attemptTimes) {
            // Lấy tất cả answers của attempt này
            List<UserAnswer> attemptAnswers = userAnswerRepository.findByUserAndQuizAndAttemptTime(
                userId, quizId, attemptTime);
            
            if (!attemptAnswers.isEmpty()) {
                // Tính score cho attempt này
                Double score = calculateScoreForAttempt(attemptAnswers);
                
                // Nếu score < 70% thì coi là failed attempt
                if (score < PASSING_SCORE) {
                    failedCount++;
                }
            }
        }
        
        return failedCount;
    }
    
    /**
     * Kiểm tra xem quiz có bị lock không (đã làm sai >= 2 lần)
     */
    @Transactional(readOnly = true)
    public boolean isQuizLocked(Integer userId, Integer quizId) {
        long failedCount = getFailedAttemptCount(userId, quizId);
        return failedCount >= MAX_FAILED_ATTEMPTS;
    }
    
    /**
     * Reset attempts - xóa tất cả UserAnswer của user cho quiz này
     * (Khi user xem lại video, reset để unlock quiz)
     */
    @Transactional
    public void resetAttempts(Integer userId, Integer quizId) {
        userAnswerRepository.deleteByUserAndQuiz(userId, quizId);
    }
}

