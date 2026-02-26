package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.entity.Answer;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Question;
import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.exception.BusinessValidationException;
import com.mycompany.sentry.exception.QuizNotFoundException;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.mycompany.sentry.constant.AppConstants.*;

@Slf4j
@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    @Autowired
    private QuizService quizService;

    @Autowired
    private UserAnswerService userAnswerService;

    @Autowired
    private QuizResultService quizResultService;

    @Autowired
    private QuizImportService quizImportService;
    
    @Autowired
    private ProgressService progressService;

    /**
     * POST /api/quiz/create
     * Giáo viên tạo quiz mới cho bài học
     * Lưu ý: Route này phải đặt trước @GetMapping("/{quizId}") để tránh conflict
     */
    @PostMapping(value = "/create", consumes = "application/json")
    @PreAuthorize(SECURITY_HAS_TEACHER_OR_ADMIN)
    public ResponseEntity<ApiResponse<Map<String, Object>>> createQuiz(@Valid @RequestBody CreateQuizRequest request) {
        // Tạo quiz với questions và answers trong một transaction (tối ưu)
        // Validation được xử lý trong service layer
        Quiz quiz = quizService.createQuizWithQuestions(
            request.getLessonId(), 
            request.getTitle(), 
            request.getQuestions()
        );

        Map<String, Object> data = new HashMap<>();
        data.put("quizId", quiz.getQuizID());
        
        return ResponseEntity.ok(ApiResponse.success(MSG_QUIZ_CREATED, data));
    }

    /**
     * POST /api/quiz/import
     * Import quiz từ file Excel (.xlsx)
     * Giáo viên upload file Excel để tạo nhiều quiz cùng lúc
     */
    @PostMapping(value = "/import", consumes = "multipart/form-data")
    @PreAuthorize(SECURITY_HAS_TEACHER_OR_ADMIN)
    public ResponseEntity<ApiResponse<Map<String, Object>>> importQuizFromExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam("lessonId") Integer lessonId) {
        
        // Import quizzes từ file Excel
        List<Integer> createdQuizIds = quizImportService.importQuizzes(file, lessonId);
        
        Map<String, Object> data = new HashMap<>();
        data.put("quizIds", createdQuizIds);
        data.put("count", createdQuizIds.size());
        
        String message = String.format(MSG_QUIZ_IMPORT_SUCCESS, createdQuizIds.size());
        return ResponseEntity.ok(ApiResponse.success(message, data));
    }

    /**
     * GET /api/quiz/lesson/{lessonId}
     * Lấy quiz theo bài học
     */
    @GetMapping("/lesson/{lessonId}")
    public ResponseEntity<ApiResponse<List<QuizResponse>>> getQuizByLesson(@PathVariable Integer lessonId) {
        // Use method with JOIN FETCH to avoid N+1 query problem
        List<Quiz> quizzes = quizService.getQuizByLessonIdWithDetails(lessonId);
        List<QuizResponse> quizResponses = quizzes.stream()
                .map(this::convertToQuizResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(quizResponses));
    }

    /**
     * GET /api/quiz/{quizId}
     * Xem chi tiết quiz (câu hỏi, đáp án)
     */
    @GetMapping("/{quizId}")
    public ResponseEntity<ApiResponse<QuizResponse>> getQuizDetail(@PathVariable Integer quizId) {
        // Use method with JOIN FETCH to avoid N+1 query problem
        Quiz quiz = quizService.getQuizByIdWithDetails(quizId)
                .orElseThrow(() -> new QuizNotFoundException(quizId));

        QuizResponse quizResponse = convertToQuizResponse(quiz);

        return ResponseEntity.ok(ApiResponse.success(quizResponse));
    }

    /**
     * POST /api/quiz/submit
     * Người dùng nộp bài
     */
    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<QuizResultResponse>> submitQuiz(
            @RequestBody SubmitQuizRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        // Nếu không có userDetails, sử dụng userId từ request
        Integer userId = userDetails != null ? userDetails.getUser().getUserID() : request.getUserId();
        
        if (userId == null) {
            throw new BusinessValidationException("User ID is required");
        }

        // Validate request
        if (request.getAnswers() == null || request.getAnswers().isEmpty()) {
            throw new BusinessValidationException("At least one answer is required");
        }

        // Batch submit tất cả answers cùng lúc (tối ưu)
        userAnswerService.submitAnswers(userId, request.getQuizId(), request.getAnswers());

        // Lấy kết quả chi tiết
        QuizResultResponse result = quizResultService.getQuizResult(userId, request.getQuizId());
        
        // Nếu quiz đã pass (>= 70%), kiểm tra xem video đã xem chưa
        // Nếu video đã xem, tự động đánh dấu lesson hoàn thành
        if (result.getIsPassed() != null && result.getIsPassed()) {
            try {
                // Lấy lesson từ quiz
                Quiz quiz = quizService.getQuizByIdWithDetails(request.getQuizId())
                        .orElseThrow(() -> new QuizNotFoundException(request.getQuizId()));
                
                if (quiz.getLesson() != null && userDetails != null) {
                    Lesson lesson = quiz.getLesson();
                    User user = userDetails.getUser();
                    
                    // Đánh dấu quiz đã pass (sẽ tự động đánh dấu lesson hoàn thành nếu video đã xem)
                    progressService.markQuizAsPassed(user, lesson);
                }
            } catch (Exception e) {
                // Log lỗi nhưng không throw để không ảnh hưởng đến việc trả về kết quả quiz
                // User vẫn có thể xem kết quả quiz của mình
                log.error("Error marking quiz as passed for lesson completion: {}", e.getMessage(), e);
            }
        }

        return ResponseEntity.ok(ApiResponse.success(MSG_QUIZ_SUBMITTED, result));
    }

    /**
     * GET /api/quiz/result/{userId}/{quizId}
     * Xem kết quả quiz của user với chi tiết từng câu hỏi
     */
    @GetMapping("/result/{userId}/{quizId}")
    public ResponseEntity<ApiResponse<QuizResultResponse>> getQuizResult(
            @PathVariable Integer userId,
            @PathVariable Integer quizId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        // Kiểm tra quyền: user chỉ có thể xem kết quả của chính mình, trừ khi là Teacher/Admin
        if (userDetails != null) {
            Integer currentUserId = userDetails.getUser().getUserID();
            boolean isTeacherOrAdmin = userDetails.getAuthorities().stream()
                    .anyMatch(a -> 
                        a.getAuthority().equals(ROLE_AUTH_TEACHER) ||
                        a.getAuthority().equals(ROLE_AUTH_ADMIN)
                    );
            
            if (!currentUserId.equals(userId) && !isTeacherOrAdmin) {
                throw new BusinessValidationException(MSG_CANNOT_VIEW_RESULT);
            }
        }

        QuizResultResponse result = quizResultService.getQuizResult(userId, quizId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * PUT /api/quiz/{quizId}
     * Cập nhật quiz (chỉ Teacher/Admin)
     * Smart Update: So sánh và update từng question/answer thay vì xóa hết rồi tạo lại
     */
    @PutMapping(value = "/{quizId}", consumes = "application/json")
    @PreAuthorize(SECURITY_HAS_TEACHER_OR_ADMIN)
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateQuiz(
            @PathVariable Integer quizId,
            @Valid @RequestBody CreateQuizRequest request) {
        // Update quiz with questions (validation và business logic trong service layer)
        quizService.updateQuizWithQuestions(quizId, request.getTitle(), request.getQuestions());

        Map<String, Object> data = new HashMap<>();
        data.put("quizId", quizId);
        
        return ResponseEntity.ok(ApiResponse.success(MSG_QUIZ_UPDATED, data));
    }

    /**
     * DELETE /api/quiz/{quizId}
     * Xóa quiz
     *
     * Business rule mới:
     * - Teacher không được phép xóa quiz nữa (mỗi lesson có 1 quiz cố định)
     * - Nếu cần xóa hoàn toàn, chỉ ADMIN mới có thể thao tác (tránh giáo viên tự ý xóa)
     */
    @DeleteMapping("/{quizId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteQuiz(@PathVariable Integer quizId) {
        quizService.deleteQuiz(quizId);
        return ResponseEntity.ok(ApiResponse.success(MSG_QUIZ_DELETED, null));
    }

    // Helper methods
    private QuizResponse convertToQuizResponse(Quiz quiz) {
        QuizResponse response = new QuizResponse();
        response.setQuizId(quiz.getQuizID());
        response.setTitle(quiz.getTitle());
        response.setLessonId(quiz.getLesson() != null ? quiz.getLesson().getLessonID() : null);

        if (quiz.getQuestions() != null) {
            List<QuestionResponse> questionResponses = quiz.getQuestions().stream()
                    .map(this::convertToQuestionResponse)
                    .collect(Collectors.toList());
            response.setQuestions(questionResponses);
        }

        return response;
    }

    private QuestionResponse convertToQuestionResponse(Question question) {
        QuestionResponse response = new QuestionResponse();
        response.setQuestionId(question.getQuestionID());
        response.setQuestionText(question.getQuestionText());
        response.setTimeLimit(question.getTimeLimit());

        if (question.getAnswers() != null) {
            List<AnswerResponse> answerResponses = question.getAnswers().stream()
                    .map(this::convertToAnswerResponse)
                    .collect(Collectors.toList());
            response.setAnswers(answerResponses);
        }

        return response;
    }

    private AnswerResponse convertToAnswerResponse(Answer answer) {
        AnswerResponse response = new AnswerResponse();
        response.setAnswerId(answer.getAnswerID());
        response.setText(answer.getAnswerText());
        response.setIsCorrect(answer.getIsCorrect());
        response.setAnswerNumber(answer.getAnswerNumber());
        return response;
    }

    // Validation logic đã được chuyển sang QuizService.validateQuizBusinessRules()
    // Exception handler đã được chuyển sang GlobalExceptionHandler
}

