package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Question;
import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.exception.BusinessValidationException;
import com.mycompany.sentry.exception.LessonNotFoundException;
import com.mycompany.sentry.exception.QuizNotFoundException;
import com.mycompany.sentry.repository.LessonRepository;
import com.mycompany.sentry.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.mycompany.sentry.constant.AppConstants.MSG_QUESTION_MUST_HAVE_CORRECT_ANSWER;

@Service
public class QuizService {

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private AnswerService answerService;

    @Transactional
    public Quiz createQuiz(Integer lessonId, String title) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new LessonNotFoundException(lessonId));
        
        Quiz quiz = new Quiz();
        quiz.setLesson(lesson);
        quiz.setTitle(title);
        return quizRepository.save(quiz);
    }
    
    /**
     * Validate business rules cho quiz:
     * - Mỗi question phải có ít nhất 1 correct answer
     */
    public void validateQuizBusinessRules(List<com.mycompany.sentry.dto.QuestionDTO> questions) {
        if (questions == null || questions.isEmpty()) {
            return; // Đã được validate bởi @Size annotation
        }

        for (int i = 0; i < questions.size(); i++) {
            com.mycompany.sentry.dto.QuestionDTO question = questions.get(i);
            if (question.getAnswers() == null || question.getAnswers().isEmpty()) {
                continue; // Đã được validate bởi @Size annotation
            }

            // Kiểm tra có ít nhất 1 correct answer
            long correctAnswerCount = question.getAnswers().stream()
                    .filter(answer -> answer.getIsCorrect() != null && answer.getIsCorrect())
                    .count();

            if (correctAnswerCount == 0) {
                String questionPreview = question.getQuestionText() != null && question.getQuestionText().length() > 50 
                    ? question.getQuestionText().substring(0, 50) + "..." 
                    : question.getQuestionText();
                throw new BusinessValidationException(
                    String.format(MSG_QUESTION_MUST_HAVE_CORRECT_ANSWER, i + 1, questionPreview)
                );
            }
        }
    }
    
    /**
     * Tạo quiz với questions và answers trong một transaction
     * Tối ưu hơn so với tạo từng cái một
     */
    @Transactional
    public Quiz createQuizWithQuestions(Integer lessonId, String title, List<com.mycompany.sentry.dto.QuestionDTO> questions) {
        // Validate business rules
        validateQuizBusinessRules(questions);
        
        // Business rule: mỗi lesson chỉ được có 1 quiz
        List<Quiz> existingQuizzes = quizRepository.findByLesson_LessonID(lessonId);
        if (existingQuizzes != null && !existingQuizzes.isEmpty()) {
            throw new BusinessValidationException(
                "Bài học này đã có quiz. Bạn chỉ có thể chỉnh sửa quiz hiện tại, không thể tạo quiz mới khác."
            );
        }
        
        // Tạo quiz
        Quiz quiz = createQuiz(lessonId, title);
        
        // Tạo tất cả questions và answers
        if (questions != null && !questions.isEmpty()) {
            for (com.mycompany.sentry.dto.QuestionDTO questionDTO : questions) {
                questionService.addQuestionToQuiz(quiz.getQuizID(), questionDTO);
            }
        }
        
        return quiz;
    }
    
    @Transactional(readOnly = true)
    public List<Quiz> findByLesson(Lesson lesson) {
        return quizRepository.findByLesson_LessonID(lesson.getLessonID());
    }

    @Transactional(readOnly = true)
    public List<Quiz> getQuizByLessonId(Integer lessonId) {
        return quizRepository.findByLesson_LessonID(lessonId);
    }

    public Optional<Quiz> getQuizById(Integer quizId) {
        return quizRepository.findById(quizId);
    }

    
    public Optional<Quiz> getQuizByIdWithDetails(Integer quizId) {
        Optional<Quiz> quizOpt = quizRepository.findByIdWithQuestions(quizId);
        if (quizOpt.isPresent()) {
            Quiz quiz = quizOpt.get();
            // Load answers for all questions in one query to avoid N+1 problem
            if (quiz.getQuestions() != null && !quiz.getQuestions().isEmpty()) {
                loadAnswersForQuestions(quiz.getQuestions());
            }
        }
        return quizOpt;
    }
    
    
    public List<Quiz> getQuizByLessonIdWithDetails(Integer lessonId) {
        List<Quiz> quizzes = quizRepository.findByLessonIdWithQuestions(lessonId);
        // Load answers for all questions in all quizzes
        quizzes.forEach(quiz -> {
            if (quiz.getQuestions() != null && !quiz.getQuestions().isEmpty()) {
                loadAnswersForQuestions(quiz.getQuestions());
            }
        });
        return quizzes;
    }

    @Transactional
    public void deleteQuiz(Integer quizId) {
        // Kiểm tra quiz có tồn tại không
        quizRepository.findById(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));
        
        // Xóa tất cả UserAnswer, Answers, Questions trước khi xóa Quiz
        // (để tránh foreign key constraint)
        questionService.deleteAllQuestionsByQuiz(quizId);
        
        // Sau đó xóa quiz
        quizRepository.deleteById(quizId);
        quizRepository.flush();
    }
    
    /**
     * Update quiz with questions (full update including questions sync)
     * This method handles both quiz title update and questions synchronization
     */
    @Transactional
    public Quiz updateQuizWithQuestions(Integer quizId, String title, List<com.mycompany.sentry.dto.QuestionDTO> questions) {
        // Validate business rules
        validateQuizBusinessRules(questions);
        
        // Update quiz title
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));
        quiz.setTitle(title);
        quiz = quizRepository.save(quiz);
        
        // Sync questions (add/update/delete as needed)
        if (questions != null) {
            questionService.syncQuestions(quizId, questions);
        }
        
        return quiz;
    }
    
    /**
     * Helper method to load answers for a list of questions in one query
     * Avoids N+1 query problem
     */
    private void loadAnswersForQuestions(List<Question> questions) {
        if (questions == null || questions.isEmpty()) {
            return;
        }
        
        List<Integer> questionIds = questions.stream()
                .map(Question::getQuestionID)
                .collect(Collectors.toList());
        
        Map<Integer, List<Answer>> answersMap = 
            answerService.getAnswersByQuestionIds(questionIds);
        
        questions.forEach(question -> {
            List<Answer> answers = answersMap.get(question.getQuestionID());
            question.setAnswers(answers != null ? answers : new ArrayList<>());
        });
    }
}
