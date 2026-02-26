package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.CreateQuizRequest;
import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.exception.ExcelParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
public class QuizImportService {

    @Autowired
    private ExcelParserService excelParserService;
    
    @Autowired
    private QuizService quizService;
    
    /**
     * Import quizzes từ file Excel
     * - Nếu lesson chưa có quiz: tạo quiz mới
     * - Nếu lesson đã có quiz: cập nhật quiz hiện tại
     * @Transactional để rollback toàn bộ nếu có lỗi
     * 
     * @param file File Excel (.xlsx)
     * @param lessonId ID của lesson chứa quiz
     * @return Danh sách ID của các quiz đã tạo/cập nhật
     */
    @Transactional
    public List<Integer> importQuizzes(MultipartFile file, Integer lessonId) {
        // 1. Parse Excel file thành danh sách CreateQuizRequest
        List<CreateQuizRequest> quizRequests = excelParserService.parseQuizExcel(file, lessonId);
        
        // Business rule mới: mỗi lesson chỉ có 1 quiz
        // => Không cho phép import nhiều quiz cho cùng 1 lesson trong 1 file
        if (quizRequests.size() > 1) {
            throw new ExcelParseException(
                "Mỗi bài học chỉ được phép có 1 quiz. Vui lòng để 1 sheet (1 quiz) trong file Excel.",
                null
            );
        }
        
        List<Integer> createdQuizIds = new ArrayList<>();
        
        // 2. Tạo hoặc cập nhật quiz
        for (CreateQuizRequest request : quizRequests) {
            try {
                // Kiểm tra xem lesson đã có quiz chưa
                List<Quiz> existingQuizzes = quizService.getQuizByLessonId(request.getLessonId());
                
                Quiz quiz;
                if (existingQuizzes != null && !existingQuizzes.isEmpty()) {
                    // Lesson đã có quiz => Cập nhật quiz hiện tại
                    Quiz existingQuiz = existingQuizzes.get(0);
                    quiz = quizService.updateQuizWithQuestions(
                        existingQuiz.getQuizID(),
                        request.getTitle(),
                        request.getQuestions()
                    );
                } else {
                    // Lesson chưa có quiz => Tạo quiz mới
                    quiz = quizService.createQuizWithQuestions(
                        request.getLessonId(),
                        request.getTitle(),
                        request.getQuestions()
                    );
                }
                                
                createdQuizIds.add(quiz.getQuizID());
                
            } catch (Exception e) {
                // Nếu có lỗi, @Transactional sẽ rollback toàn bộ
                throw new ExcelParseException(
                    String.format("Lỗi khi import quiz '%s': %s", request.getTitle(), e.getMessage()),
                    e
                );
            }
        }
        
        return createdQuizIds;
    }
    
    /**
     * Đếm số quiz có trong file Excel (không tạo, chỉ preview)
     */
    public int countQuizzesInFile(MultipartFile file, Integer lessonId) {
        try {
            List<CreateQuizRequest> quizRequests = excelParserService.parseQuizExcel(file, lessonId);
            return quizRequests.size();
        } catch (Exception e) {
            throw new ExcelParseException("Không thể đọc file Excel: " + e.getMessage(), e);
        }
    }
}

