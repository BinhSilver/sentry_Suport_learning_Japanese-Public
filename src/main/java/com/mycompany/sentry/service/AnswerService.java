package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.AnswerDTO;
import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.Question;
import com.mycompany.sentry.repository.AnswerRepository;
import com.mycompany.sentry.repository.QuestionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AnswerService {

    @Autowired
    private AnswerRepository answerRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Transactional
    public void addAnswersToQuestion(Integer questionId, List<AnswerDTO> answerDTOs) {
        if (answerDTOs == null || answerDTOs.isEmpty()) {
            return;
        }
        
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));

        // Tạo tất cả answers trước, sau đó batch save để tối ưu performance
        List<Answer> answers = new java.util.ArrayList<>();
        for (AnswerDTO answerDTO : answerDTOs) {
            Answer answer = new Answer();
            answer.setQuestion(question);
            answer.setAnswerText(answerDTO.getText());
            // Nếu AnswerNumber = null thì luôn coi là sai (chưa trả lời)
            boolean isCorrect = answerDTO.getAnswerNumber() != null ?
                (answerDTO.getIsCorrect() != null ? answerDTO.getIsCorrect() : false) : false;
            answer.setIsCorrect(isCorrect);
            answer.setAnswerNumber(answerDTO.getAnswerNumber());
            answers.add(answer);
        }
        
        // Batch save tất cả answers cùng lúc
        answerRepository.saveAll(answers);
    }

    public List<Answer> getAnswersByQuestion(Integer questionId) {
        return answerRepository.findByQuestion_QuestionID(questionId);
    }

    /**
     * Get answers for multiple questions at once to avoid N+1 problem
     */
    public Map<Integer, List<Answer>> getAnswersByQuestionIds(List<Integer> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return new java.util.HashMap<>();
        }
        List<Answer> answers = answerRepository.findByQuestionIds(questionIds);
        return answers.stream()
                .collect(Collectors.groupingBy(answer -> answer.getQuestion().getQuestionID()));
    }

    public Answer getAnswerById(Integer answerId) {
        return answerRepository.findById(answerId)
                .orElseThrow(() -> new IllegalArgumentException("Answer not found with id: " + answerId));
    }

    @Transactional
    public void deleteAnswersByQuestion(Integer questionId) {
        List<Answer> answers = answerRepository.findByQuestion_QuestionID(questionId);
        if (answers != null && !answers.isEmpty()) {
            answerRepository.deleteAll(answers);
            answerRepository.flush(); // Flush để đảm bảo xóa ngay lập tức
        }
    }

    @Transactional
    public void deleteAnswersByQuizId(Integer quizId) {
        answerRepository.deleteByQuizId(quizId);
        answerRepository.flush();
    }

    /**
     * Cập nhật answers cho một question
     * - Xóa answers không còn trong danh sách mới
     * - Update answers có answerId trong danh sách mới
     * - Tạo mới answers không có answerId
     */
    @Transactional
    public void updateAnswersForQuestion(Integer questionId, List<AnswerDTO> newAnswers) {
        if (newAnswers == null || newAnswers.isEmpty()) {
            // Nếu không có answers mới, xóa hết answers cũ
            deleteAnswersByQuestion(questionId);
            return;
        }

        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));

        // Lấy danh sách answers hiện tại
        List<Answer> existingAnswers = answerRepository.findByQuestion_QuestionID(questionId);
        Map<Integer, Answer> existingMap = existingAnswers.stream()
                .collect(Collectors.toMap(Answer::getAnswerID, a -> a));

        // Lấy danh sách answer IDs từ request (chỉ những cái có ID)
        Set<Integer> newAnswerIds = newAnswers.stream()
                .map(AnswerDTO::getAnswerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // XÓA: Answers không còn trong danh sách mới
        existingAnswers.stream()
                .filter(a -> !newAnswerIds.contains(a.getAnswerID()))
                .forEach(a -> answerRepository.deleteById(a.getAnswerID()));

        // UPDATE hoặc CREATE: Xử lý tất cả answers, sau đó batch save
        List<Answer> answersToSave = new java.util.ArrayList<>();
        for (AnswerDTO answerDTO : newAnswers) {
            if (answerDTO.getAnswerId() != null && existingMap.containsKey(answerDTO.getAnswerId())) {
                // UPDATE existing answer
                Answer answer = existingMap.get(answerDTO.getAnswerId());
                answer.setAnswerText(answerDTO.getText());
                // Nếu AnswerNumber = null thì luôn coi là sai (chưa trả lời)
                boolean isCorrect = answerDTO.getAnswerNumber() != null ?
                    (answerDTO.getIsCorrect() != null ? answerDTO.getIsCorrect() : false) : false;
                answer.setIsCorrect(isCorrect);
                answer.setAnswerNumber(answerDTO.getAnswerNumber());
                answersToSave.add(answer);
            } else {
                // CREATE new answer
                Answer newAnswer = new Answer();
                newAnswer.setQuestion(question);
                newAnswer.setAnswerText(answerDTO.getText());
                // Nếu AnswerNumber = null thì luôn coi là sai (chưa trả lời)
                boolean isCorrect = answerDTO.getAnswerNumber() != null ?
                    (answerDTO.getIsCorrect() != null ? answerDTO.getIsCorrect() : false) : false;
                newAnswer.setIsCorrect(isCorrect);
                newAnswer.setAnswerNumber(answerDTO.getAnswerNumber());
                answersToSave.add(newAnswer);
            }
        }
        
        // Batch save tất cả answers cùng lúc
        if (!answersToSave.isEmpty()) {
            answerRepository.saveAll(answersToSave);
        }
        answerRepository.flush();
    }
}

