package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.AnswerDTO;
import com.mycompany.sentry.dto.CreateQuizRequest;
import com.mycompany.sentry.dto.QuestionDTO;
import com.mycompany.sentry.exception.ExcelParseException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExcelParserService {

    private static final String COLUMN_QUESTION = "Question";
    private static final String COLUMN_ANSWER = "Answer";

    /**
     * Parse file Excel thành danh sách CreateQuizRequest
     * Format: 2 cột (Question | Answer)
     * - Mỗi sheet = 1 quiz
     * - Dòng có Question = câu hỏi mới
     * - Dòng không có Question = đáp án của câu hỏi trước
     * - Đáp án kết thúc bằng * = đáp án đúng
     */
    public List<CreateQuizRequest> parseQuizExcel(MultipartFile file, Integer lessonId) {
        validateFile(file);
        
        List<CreateQuizRequest> quizRequests = new ArrayList<>();
        
        Workbook workbook;
        try (InputStream inputStream = file.getInputStream()) {
            workbook = new XSSFWorkbook(inputStream);
        } catch (IOException e) {
            throw new ExcelParseException("Không thể đọc file Excel. File có thể bị hỏng, không phải định dạng XLSX, hoặc có định dạng không hợp lệ.", e);
        }

        try {
            int numberOfSheets = workbook.getNumberOfSheets();
            if (numberOfSheets == 0) {
                throw new ExcelParseException("File Excel không có sheet nào");
            }
            
            // Mỗi sheet = 1 quiz
            for (int i = 0; i < numberOfSheets; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String quizTitle = sheet.getSheetName();
                
                // Skip sheet nếu tên bắt đầu bằng "Hướng dẫn" hoặc "Template"
                if (quizTitle.startsWith("Hướng dẫn") || quizTitle.startsWith("Template")) {
                    continue;
                }
                
                CreateQuizRequest quizRequest = parseSheet(sheet, lessonId);
                if (quizRequest != null && !quizRequest.getQuestions().isEmpty()) {
                    quizRequests.add(quizRequest);
                }
            }
            
            // Kiểm tra số lượng quiz không vượt quá giới hạn
            if (quizRequests.size() > AppConstants.MAX_QUIZZES_PER_FILE) {
                throw new ExcelParseException(
                    String.format("File Excel chứa quá nhiều quiz (%d). Số lượng tối đa cho phép là %d quiz per file",
                        quizRequests.size(), AppConstants.MAX_QUIZZES_PER_FILE)
                );
            }

            if (quizRequests.isEmpty()) {
                throw new ExcelParseException("Không tìm thấy quiz hợp lệ nào trong file Excel");
            }

        } catch (Exception e) {
            throw new ExcelParseException("Lỗi khi xử lý file Excel: " + e.getMessage(), e);
        } finally {
            // Đảm bảo workbook được đóng
            if (workbook != null) {
                try {
                    workbook.close();
                } catch (IOException e) {
                    // Log warning nhưng không throw exception
                }
            }
        }
        
        return quizRequests;
    }
    
    /**
     * Parse một sheet thành CreateQuizRequest
     */
    private CreateQuizRequest parseSheet(Sheet sheet, Integer lessonId) {
        String sheetName = sheet.getSheetName();
        
        // Validate header
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw new ExcelParseException(sheetName, 1, "Sheet không có header");
        }
        
        validateHeader(headerRow, sheetName);
        
        List<QuestionDTO> questions = new ArrayList<>();
        QuestionDTO currentQuestion = null;
        List<AnswerDTO> currentAnswers = new ArrayList<>();
        
        // Đọc từ dòng 1 (dòng 0 là header)
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            
            // Skip empty row
            if (row == null || isEmptyRow(row)) {
                continue;
            }
            
            String questionText = getCellValueAsString(row.getCell(0));
            String answerText = getCellValueAsString(row.getCell(1));
            
            // Nếu có Question text = câu hỏi mới
            if (questionText != null && !questionText.trim().isEmpty()) {
                // Lưu câu hỏi trước (nếu có)
                if (currentQuestion != null) {
                    validateAndAddQuestion(questions, currentQuestion, currentAnswers, sheetName);
                }
                
                // Bắt đầu câu hỏi mới
                currentQuestion = new QuestionDTO();
                currentQuestion.setQuestionText(questionText.trim());
                currentQuestion.setTimeLimit(AppConstants.DEFAULT_QUESTION_TIME_LIMIT);
                currentAnswers = new ArrayList<>();
            }
            
            // Thêm đáp án vào câu hỏi hiện tại
            if (answerText != null && !answerText.trim().isEmpty()) {
                if (currentQuestion == null) {
                    throw new ExcelParseException(sheetName, rowIndex + 1, 
                        "Đáp án không thuộc câu hỏi nào. Hãy đảm bảo có câu hỏi trước khi có đáp án.");
                }
                
                AnswerDTO answer = parseAnswer(answerText.trim(), currentAnswers.size() + 1);
                currentAnswers.add(answer);
            }
        }
        
        // Lưu câu hỏi cuối cùng
        if (currentQuestion != null) {
            validateAndAddQuestion(questions, currentQuestion, currentAnswers, sheetName);
        }
        
        // Tạo CreateQuizRequest
        if (questions.isEmpty()) {
            return null; // Sheet rỗng hoặc không hợp lệ
        }
        
        CreateQuizRequest request = new CreateQuizRequest();
        request.setLessonId(lessonId);
        request.setTitle(sheetName);
        request.setQuestions(questions);
        
        return request;
    }
    
    /**
     * Validate và thêm question vào danh sách
     */
    private void validateAndAddQuestion(List<QuestionDTO> questions, QuestionDTO question, 
                                       List<AnswerDTO> answers, String sheetName) {
        if (answers.isEmpty()) {
            throw new ExcelParseException(sheetName, null, 
                String.format("Câu hỏi '%s' không có đáp án nào", question.getQuestionText()));
        }
        
        if (answers.size() < 2) {
            throw new ExcelParseException(sheetName, null, 
                String.format("Câu hỏi '%s' phải có ít nhất 2 đáp án", question.getQuestionText()));
        }
        
        // Kiểm tra có ít nhất 1 đáp án đúng
        boolean hasCorrectAnswer = answers.stream().anyMatch(AnswerDTO::getIsCorrect);
        if (!hasCorrectAnswer) {
            throw new ExcelParseException(sheetName, null, 
                String.format("Câu hỏi '%s' phải có ít nhất 1 đáp án đúng (đánh dấu * ở cuối đáp án)", 
                    question.getQuestionText()));
        }
        
        question.setAnswers(answers);
        questions.add(question);
    }
    
    /**
     * Parse answer text và xác định đáp án đúng (có dấu * ở cuối)
     */
    private AnswerDTO parseAnswer(String answerText, int answerNumber) {
        AnswerDTO answer = new AnswerDTO();
        
        // Kiểm tra đáp án đúng (có dấu * ở cuối)
        if (answerText.endsWith("*")) {
            answer.setText(answerText.substring(0, answerText.length() - 1).trim());
            answer.setIsCorrect(true);
        } else {
            answer.setText(answerText);
            answer.setIsCorrect(false);
        }
        
        answer.setAnswerNumber(answerNumber);
        return answer;
    }
    
    /**
     * Validate header của sheet
     */
    private void validateHeader(Row headerRow, String sheetName) {
        String col1 = getCellValueAsString(headerRow.getCell(0));
        String col2 = getCellValueAsString(headerRow.getCell(1));
        
        // Trim và loại bỏ ký tự thừa
        col1 = col1 != null ? col1.trim().replaceAll("\\s+", " ") : "";
        col2 = col2 != null ? col2.trim().replaceAll("\\s+", " ") : "";
        
        if (!COLUMN_QUESTION.equalsIgnoreCase(col1)) {
            throw new ExcelParseException(sheetName, 1, 
                String.format("Cột 1 phải là '%s' (tìm thấy '%s')", COLUMN_QUESTION, col1));
        }
        
        if (!COLUMN_ANSWER.equalsIgnoreCase(col2)) {
            throw new ExcelParseException(sheetName, 1, 
                String.format("Cột 2 phải là '%s' (tìm thấy '%s')", COLUMN_ANSWER, col2));
        }
    }
    
    /**
     * Validate file upload
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ExcelParseException("File Excel không được để trống");
        }

        // Kiểm tra kích thước file
        if (file.getSize() > AppConstants.MAX_EXCEL_FILE_SIZE) {
            throw new ExcelParseException(
                String.format("File Excel quá lớn (%.2f MB). Kích thước tối đa cho phép là 50MB",
                    file.getSize() / (1024.0 * 1024.0))
            );
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.endsWith(".xlsx")) {
            throw new ExcelParseException("File phải có định dạng .xlsx");
        }
    }
    
    /**
     * Kiểm tra row có rỗng không
     */
    private boolean isEmptyRow(Row row) {
        if (row == null) {
            return true;
        }
        
        for (int i = 0; i < 2; i++) {
            Cell cell = row.getCell(i);
            String value = getCellValueAsString(cell);
            if (value != null && !value.trim().isEmpty()) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Lấy giá trị cell dưới dạng String
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    // Convert số thành string (loại bỏ .0 nếu là số nguyên)
                    double numValue = cell.getNumericCellValue();
                    if (numValue == (long) numValue) {
                        return String.valueOf((long) numValue);
                    } else {
                        return String.valueOf(numValue);
                    }
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            case BLANK:
                return null;
            default:
                return null;
        }
    }
}

