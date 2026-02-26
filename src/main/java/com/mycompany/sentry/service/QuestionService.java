package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.QuestionDTO;
import com.mycompany.sentry.entity.Question;
import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.repository.QuestionRepository;
import com.mycompany.sentry.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.mycompany.sentry.constant.AppConstants.*;

@Service
public class QuestionService {

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private AnswerService answerService;

    @Autowired
    private com.mycompany.sentry.service.UserAnswerService userAnswerService;

    @Transactional
    public Question addQuestionToQuiz(Integer quizId, QuestionDTO questionDTO) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException(String.format(MSG_QUIZ_NOT_FOUND, quizId)));

        Question question = new Question();
        question.setQuiz(quiz);
        question.setQuestionText(questionDTO.getQuestionText());
        question.setTimeLimit(questionDTO.getTimeLimit() != null ? questionDTO.getTimeLimit() : DEFAULT_QUESTION_TIME_LIMIT);
        
        Question savedQuestion = questionRepository.save(question);

        // Thêm các đáp án cho câu hỏi
        if (questionDTO.getAnswers() != null && !questionDTO.getAnswers().isEmpty()) {
            answerService.addAnswersToQuestion(savedQuestion.getQuestionID(), questionDTO.getAnswers());
        }

        return savedQuestion;
    }

    public List<Question> getQuestionsByQuiz(Integer quizId) {
        return questionRepository.findByQuiz_QuizID(quizId);
    }

    public Question getQuestionById(Integer questionId) {
        return questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException(String.format(MSG_QUESTION_NOT_FOUND, questionId)));
    }

    @Transactional
    public void deleteQuestion(Integer questionId) {
        // BƯỚC 1: Xóa tất cả UserAnswer trước (để tránh foreign key constraint)
        userAnswerService.deleteAllUserAnswersByQuestion(questionId);
        
        // BƯỚC 2: Xóa tất cả answers của question
        answerService.deleteAnswersByQuestion(questionId);
        
        // BƯỚC 3: Sau đó mới xóa question
        questionRepository.deleteById(questionId);
        questionRepository.flush();
    }

    @Transactional
    public void deleteAllQuestionsByQuiz(Integer quizId) {
        // BƯỚC 1: Xóa tất cả UserAnswer trước (để tránh foreign key constraint)
        userAnswerService.deleteAllUserAnswersByQuiz(quizId);
        
        // BƯỚC 2: Xóa tất cả answers (sử dụng query trực tiếp để tránh lazy loading)
        answerService.deleteAnswersByQuizId(quizId);
        
        // BƯỚC 3: Sau đó xóa tất cả questions (sử dụng query trực tiếp)
        questionRepository.deleteByQuizId(quizId);
        
        // Flush để đảm bảo xóa ngay lập tức
        questionRepository.flush();
    }

    /**
     * Cập nhật một question và các answers của nó
     */
    @Transactional
    public Question updateQuestion(Integer questionId, QuestionDTO questionDTO) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException(String.format(MSG_QUESTION_NOT_FOUND, questionId)));
        
        // Cập nhật thông tin question
        question.setQuestionText(questionDTO.getQuestionText());
        question.setTimeLimit(questionDTO.getTimeLimit() != null ? questionDTO.getTimeLimit() : DEFAULT_QUESTION_TIME_LIMIT);
        
        Question savedQuestion = questionRepository.save(question);
        
        // Cập nhật answers
        if (questionDTO.getAnswers() != null) {
            answerService.updateAnswersForQuestion(questionId, questionDTO.getAnswers());
        }
        
        return savedQuestion;
    }
    
    /**
     * Sync questions: So sánh và update/create/delete questions theo request
     * Smart update thay vì xóa hết rồi tạo lại
     */
    @Transactional
    public void syncQuestions(Integer quizId, List<QuestionDTO> newQuestions) {
        // Lấy danh sách questions hiện tại
        List<Question> existingQuestions = getQuestionsByQuiz(quizId);
        java.util.Map<Integer, Question> existingQuestionMap = existingQuestions.stream()
                .collect(java.util.stream.Collectors.toMap(Question::getQuestionID, q -> q));

        // Lấy danh sách question IDs từ request (chỉ những cái có ID)
        java.util.Set<Integer> newQuestionIds = newQuestions != null ? 
                newQuestions.stream()
                        .map(QuestionDTO::getQuestionId)
                        .filter(java.util.Objects::nonNull)
                        .collect(java.util.stream.Collectors.toSet()) : java.util.Set.of();

        // XÓA: Questions không còn trong danh sách mới
        existingQuestions.stream()
                .filter(q -> !newQuestionIds.contains(q.getQuestionID()))
                .forEach(q -> deleteQuestion(q.getQuestionID()));

        // UPDATE hoặc CREATE: Xử lý từng question trong request
        if (newQuestions != null && !newQuestions.isEmpty()) {
            for (QuestionDTO questionDTO : newQuestions) {
                if (questionDTO.getQuestionId() != null && 
                    existingQuestionMap.containsKey(questionDTO.getQuestionId())) {
                    // UPDATE existing question
                    updateQuestion(questionDTO.getQuestionId(), questionDTO);
                } else {
                    // CREATE new question
                    addQuestionToQuiz(quizId, questionDTO);
                }
            }
        } else {
            // Nếu không có questions trong request, xóa hết questions cũ
            existingQuestions.forEach(q -> deleteQuestion(q.getQuestionID()));
        }
    }
}

