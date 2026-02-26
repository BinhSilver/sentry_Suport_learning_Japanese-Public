package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.QuestionResultResponse;
import com.mycompany.sentry.dto.QuizResultResponse;
import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.UserAnswer;
import com.mycompany.sentry.repository.QuizRepository;
import com.mycompany.sentry.repository.UserAnswerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class QuizResultService {

    @Autowired
    private UserAnswerRepository userAnswerRepository;
    
    @Autowired
    private AnswerService answerService;
    
    @Autowired
    private QuizRepository quizRepository;

    /**
     * Helper method: Parse AnswerID từ UserAnswer.userAnswer
     * Format: "ANSWER_ID:123" hoặc chỉ là AnswerText (backward compatibility)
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
        return null; // Không phải format ANSWER_ID:, trả về null
    }

    /**
     * Helper method: Kiểm tra đáp án có đúng không dựa trên AnswerID
     */
    private boolean isAnswerCorrect(String userAnswerText, List<Answer> correctAnswers) {
        if (userAnswerText == null || userAnswerText.isEmpty()) {
            return false;
        }
        
        // Nếu là "UNANSWERED" thì luôn sai
        if ("UNANSWERED".equals(userAnswerText)) {
            return false;
        }
        
        // Parse AnswerID từ userAnswer
        Integer userAnswerId = parseAnswerIdFromUserAnswer(userAnswerText);
        
        if (userAnswerId != null) {
            // So sánh bằng AnswerID (cách mới)
            return correctAnswers.stream()
                    .anyMatch(ans -> ans.getAnswerID().equals(userAnswerId));
        } else {
            // Backward compatibility: So sánh bằng AnswerText (cách cũ)
            return correctAnswers.stream()
                    .anyMatch(ans -> ans.getAnswerText().equals(userAnswerText));
        }
    }

    /**
     * Helper method: Lấy AnswerText từ AnswerID để hiển thị
     */
    private String getAnswerTextFromUserAnswer(String userAnswerText, List<Answer> allAnswers) {
        if (userAnswerText == null || userAnswerText.isEmpty()) {
            return "";
        }
        
        // Nếu là "UNANSWERED" thì trả về thông báo
        if ("UNANSWERED".equals(userAnswerText)) {
            return "Bạn chưa trả lời câu này";
        }
        
        // Parse AnswerID từ userAnswer
        Integer userAnswerId = parseAnswerIdFromUserAnswer(userAnswerText);
        
        if (userAnswerId != null) {
            // Tìm Answer từ AnswerID để lấy AnswerText
            Answer selectedAnswer = allAnswers.stream()
                    .filter(ans -> ans.getAnswerID().equals(userAnswerId))
                    .findFirst()
                    .orElse(null);
            
            if (selectedAnswer != null) {
                return selectedAnswer.getAnswerText();
            }
        }
        
        // Backward compatibility: Trả về userAnswerText như cũ
        return userAnswerText;
    }

    /**
     * Lấy kết quả quiz của user (chỉ lấy attempt mới nhất)
     * Tối ưu: batch load tất cả answers để tránh N+1 query problem
     */
    @Transactional(readOnly = true)
    public QuizResultResponse getQuizResult(Integer userId, Integer quizId) {
        // Lấy answers của attempt mới nhất
        List<UserAnswer> answers = userAnswerRepository.findLatestAttemptAnswers(userId, quizId);

        if (answers.isEmpty()) {
            throw new RuntimeException("Không tìm thấy kết quả cho quiz này!");
        }

        // Batch load tất cả questionIds
        List<Integer> questionIds = answers.stream()
                .map(ua -> ua.getQuestion().getQuestionID())
                .distinct()
                .collect(Collectors.toList());

        // Batch load tất cả correct answers cho các questions
        Map<Integer, List<Answer>> allAnswersMap = answerService.getAnswersByQuestionIds(questionIds);
        Map<Integer, List<Answer>> correctAnswersMap = allAnswersMap.entrySet().stream()
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> entry.getValue().stream()
                            .filter(ans -> ans.getIsCorrect() != null && ans.getIsCorrect())
                            .collect(Collectors.toList())
                ));

        int total = answers.size();
        int correct = 0;
        
        // Tính số câu đúng
        for (UserAnswer ua : answers) {
            Integer questionId = ua.getQuestion().getQuestionID();
            List<Answer> correctAnswers = correctAnswersMap.getOrDefault(questionId, List.of());
            
            // So sánh bằng AnswerID thay vì AnswerText
            boolean isCorrect = isAnswerCorrect(ua.getUserAnswer(), correctAnswers);
            if (isCorrect) {
                correct++;
            }
        }
        
        double score = Math.round(((double) correct / total) * 10000.0) / 100.0;
        
        // Kiểm tra đạt yêu cầu: >= 70%
        boolean isPassed = score >= 70.0;

        // Tạo danh sách chi tiết kết quả
        List<QuestionResultResponse> details = answers.stream().map(a -> {
            Integer questionId = a.getQuestion().getQuestionID();
            List<Answer> correctAnswers = correctAnswersMap.getOrDefault(questionId, List.of());
            List<Answer> allAnswers = allAnswersMap.getOrDefault(questionId, List.of());

            String correctAnswer = correctAnswers.stream()
                    .findFirst()
                    .map(Answer::getAnswerText)
                    .orElse("Không có dữ liệu");

            // Tính isCorrect bằng cách so sánh AnswerID
            boolean isCorrect = isAnswerCorrect(a.getUserAnswer(), correctAnswers);

            // Lấy AnswerText từ AnswerID để hiển thị
            String userAnswerDisplay = getAnswerTextFromUserAnswer(a.getUserAnswer(), allAnswers);
            
            // Kiểm tra xem user có chọn đáp án có AnswerNumber = null hoặc chưa trả lời không
            if ("UNANSWERED".equals(a.getUserAnswer()) || 
                (userAnswerDisplay.isEmpty() && a.getUserAnswer() != null && !a.getUserAnswer().isEmpty())) {
                // User chưa trả lời câu này hoặc không tìm thấy Answer
                userAnswerDisplay = "Bạn chưa trả lời câu này";
                isCorrect = false; // Chưa trả lời luôn sai
            }

            return new QuestionResultResponse(
                    a.getQuestion().getQuestionText(),
                    userAnswerDisplay,
                    correctAnswer,
                    isCorrect
            );
        }).toList();

        return new QuizResultResponse(
                quizId,
                answers.get(0).getQuestion().getQuiz().getTitle(),
                total,
                correct,
                score,
                isPassed,
                details
        );
    }

    /**
     * Kiểm tra xem user đã pass quiz chưa (>= 70%) - chỉ check attempt mới nhất
     * Trả về true nếu đã pass, false nếu chưa pass hoặc chưa làm quiz
     */
    @Transactional(readOnly = true)
    public boolean checkQuizPassed(Integer userId, Integer quizId) {
        // Lấy answers của attempt mới nhất
        List<UserAnswer> answers = userAnswerRepository.findLatestAttemptAnswers(userId, quizId);

        if (answers.isEmpty()) {
            return false; // Chưa làm quiz
        }

        // Batch load tất cả questionIds
        List<Integer> questionIds = answers.stream()
                .map(ua -> ua.getQuestion().getQuestionID())
                .distinct()
                .collect(Collectors.toList());
        
        // Batch load tất cả correct answers cho các questions
        Map<Integer, List<Answer>> allAnswersMap = answerService.getAnswersByQuestionIds(questionIds);
        Map<Integer, List<Answer>> correctAnswersMap = allAnswersMap.entrySet().stream()
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    entry -> entry.getValue().stream()
                            .filter(ans -> ans.getIsCorrect() != null && ans.getIsCorrect())
                            .collect(Collectors.toList())
                ));

        int total = answers.size();
        int correct = 0;

        // Tính số câu đúng
        for (UserAnswer ua : answers) {
            Integer questionId = ua.getQuestion().getQuestionID();
            List<Answer> correctAnswers = correctAnswersMap.getOrDefault(questionId, List.of());

            // So sánh bằng AnswerID thay vì AnswerText
            boolean isCorrect = isAnswerCorrect(ua.getUserAnswer(), correctAnswers);
            if (isCorrect) {
                correct++;
            }
        }

        double score = Math.round(((double) correct / total) * 10000.0) / 100.0;

        // Kiểm tra đạt yêu cầu: >= 70%
        return score >= 70.0;
    }

    /**
     * Kiểm tra xem user đã pass ít nhất một quiz trong lesson chưa
     * Trả về true nếu có ít nhất một quiz đã pass, false nếu chưa pass quiz nào hoặc không có quiz
     */
    @Transactional(readOnly = true)
    public boolean checkLessonQuizPassed(Integer userId, Integer lessonId) {
        // Lấy tất cả quiz của lesson
        List<com.mycompany.sentry.entity.Quiz> quizzes = quizRepository.findByLesson_LessonID(lessonId);
        
        if (quizzes.isEmpty()) {
            // 🔁 Thay đổi nghiệp vụ:
            // Trước đây: Nếu lesson không có quiz thì coi như đã pass.
            // Bây giờ: Quiz là bắt buộc, nên nếu chưa có quiz thì KHÔNG được coi là pass.
            return false;
        }
        
        // Kiểm tra xem có ít nhất một quiz đã pass không
        for (com.mycompany.sentry.entity.Quiz quiz : quizzes) {
            if (checkQuizPassed(userId, quiz.getQuizID())) {
                return true;
            }
        }
        
        return false;
    }
}

