package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.Question;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.entity.UserAnswer;
import com.mycompany.sentry.repository.AnswerRepository;
import com.mycompany.sentry.repository.QuestionRepository;
import com.mycompany.sentry.repository.UserAnswerRepository;
import com.mycompany.sentry.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserAnswerService {

    @Autowired
    private UserAnswerRepository userAnswerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private AnswerRepository answerRepository;
    
    @Autowired
    private AnswerService answerService;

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
    private boolean isAnswerCorrect(UserAnswer userAnswer, List<Answer> correctAnswers) {
        if (userAnswer == null || userAnswer.getUserAnswer() == null) {
            return false;
        }
        
        String userAnswerText = userAnswer.getUserAnswer();
        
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

    @Transactional
    public UserAnswer submitAnswer(Integer userId, Integer questionId, Integer userAnswerId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));
        
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));

        Answer selectedAnswer = answerRepository.findById(userAnswerId)
                .orElseThrow(() -> new IllegalArgumentException("Answer not found with id: " + userAnswerId));

        // Xóa câu trả lời cũ nếu có (để tránh duplicate khi user submit lại)
        List<UserAnswer> existingAnswers = userAnswerRepository.findByUser_UserIDAndQuestion_QuestionID(userId, questionId);
        if (!existingAnswers.isEmpty()) {
            userAnswerRepository.deleteAll(existingAnswers);
        }

        UserAnswer userAnswer = new UserAnswer();
        userAnswer.setUser(user);
        userAnswer.setQuestion(question);
        // Lưu AnswerID thay vì AnswerText để so sánh chính xác
        userAnswer.setUserAnswer("ANSWER_ID:" + selectedAnswer.getAnswerID());
        
        return userAnswerRepository.save(userAnswer);
    }
    
    /**
     * Batch submit answers cho nhiều questions cùng lúc
     * Tối ưu hơn so với submit từng cái một
     */
    @Transactional
    public List<UserAnswer> submitAnswers(Integer userId, Integer quizId, List<com.mycompany.sentry.dto.SubmitAnswerRequest> answers) {
        if (answers == null || answers.isEmpty()) {
            return new java.util.ArrayList<>();
        }
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));
        
        // Lấy tất cả questionIds và answerIds để batch load
        List<Integer> questionIds = answers.stream()
                .map(com.mycompany.sentry.dto.SubmitAnswerRequest::getQuestionId)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        
        List<Integer> answerIds = answers.stream()
                .map(com.mycompany.sentry.dto.SubmitAnswerRequest::getUserAnswerId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        
        // Batch load questions và answers
        Map<Integer, Question> questionMap = questionRepository.findAllById(questionIds).stream()
                .collect(java.util.stream.Collectors.toMap(Question::getQuestionID, q -> q));
        
        Map<Integer, Answer> answerMap = answerRepository.findAllById(answerIds).stream()
                .collect(java.util.stream.Collectors.toMap(Answer::getAnswerID, a -> a));
        
        // KHÔNG xóa answers cũ để có thể track lịch sử attempts
        // Mỗi lần submit sẽ tạo batch mới với TakenAt mới
        // Để tính score của attempt mới nhất, sẽ query theo TakenAt DESC và lấy batch đầu tiên
        
        // Tạo tất cả UserAnswer mới
        List<UserAnswer> userAnswers = new java.util.ArrayList<>();
        for (com.mycompany.sentry.dto.SubmitAnswerRequest answerRequest : answers) {
            Question question = questionMap.get(answerRequest.getQuestionId());
            if (question == null) {
                throw new IllegalArgumentException("Question not found with id: " + answerRequest.getQuestionId());
            }

            // Kiểm tra userAnswerId có hợp lệ không
            if (answerRequest.getUserAnswerId() == null) {
                // Nếu userAnswerId là null, bỏ qua câu này (câu chưa trả lời)
                continue;
            }

            Answer selectedAnswer = answerMap.get(answerRequest.getUserAnswerId());
            if (selectedAnswer == null) {
                // Kiểm tra trường hợp đặc biệt: userAnswerId = -1 nghĩa là "chưa trả lời"
                if (answerRequest.getUserAnswerId() != null && answerRequest.getUserAnswerId().equals(-1)) {
                    // Tạo một UserAnswer với text đặc biệt cho "chưa trả lời"
                    UserAnswer userAnswer = new UserAnswer();
                    userAnswer.setUser(user);
                    userAnswer.setQuestion(question);
                    userAnswer.setUserAnswer("UNANSWERED"); // Text đặc biệt để đánh dấu chưa trả lời
                    userAnswers.add(userAnswer);
                    continue;
                }

                // Nếu không tìm thấy Answer và không phải case đặc biệt, bỏ qua
                System.err.println("Warning: Answer not found with id: " + answerRequest.getUserAnswerId() +
                    " for question: " + answerRequest.getQuestionId() + ". Skipping this answer.");
                continue;
            }

            UserAnswer userAnswer = new UserAnswer();
            userAnswer.setUser(user);
            userAnswer.setQuestion(question);
            // Lưu AnswerID thay vì AnswerText để so sánh chính xác
            userAnswer.setUserAnswer("ANSWER_ID:" + selectedAnswer.getAnswerID());
            userAnswers.add(userAnswer);
        }
        
        // Batch save tất cả answers cùng lúc
        return userAnswerRepository.saveAll(userAnswers);
    }

    /**
     * Tính điểm quiz của user (chỉ tính attempt mới nhất)
     * Tối ưu: batch load tất cả correct answers để tránh N+1 query
     */
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Double calculateScore(Integer userId, Integer quizId) {
        // Lấy answers của attempt mới nhất (theo TakenAt DESC)
        List<UserAnswer> userAnswers = 
                userAnswerRepository.findLatestAttemptAnswers(userId, quizId);

        if (userAnswers.isEmpty()) {
            return 0.0;
        }

        // Batch load tất cả questionIds
        List<Integer> questionIds = userAnswers.stream()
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
        int totalQuestions = userAnswers.size();

        for (UserAnswer userAnswer : userAnswers) {
            Integer questionId = userAnswer.getQuestion().getQuestionID();
            List<Answer> correctAnswers = correctAnswersMap.getOrDefault(questionId, List.of());

            // Kiểm tra xem câu trả lời của user có đúng không
            boolean isCorrect = isAnswerCorrect(userAnswer, correctAnswers);

            if (isCorrect) {
                correctCount++;
            }
        }

        return (double) correctCount / totalQuestions * 100;
    }

    public List<UserAnswer> getUserAnswersByQuiz(Integer userId, Integer quizId) {
        return userAnswerRepository.findByUser_UserIDAndQuestion_Quiz_QuizID(userId, quizId);
    }

    @Transactional
    public void deleteAllUserAnswersByQuiz(Integer quizId) {
        userAnswerRepository.deleteByQuizId(quizId);
        userAnswerRepository.flush();
    }

    /**
     * Xóa tất cả UserAnswer theo QuestionID
     * Cần gọi method này trước khi xóa Question để tránh foreign key constraint
     */
    @Transactional
    public void deleteAllUserAnswersByQuestion(Integer questionId) {
        userAnswerRepository.deleteByQuestionId(questionId);
        userAnswerRepository.flush();
    }
}

