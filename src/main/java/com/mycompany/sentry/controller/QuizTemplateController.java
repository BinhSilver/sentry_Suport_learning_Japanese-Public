package com.mycompany.sentry.controller;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@RestController
@RequestMapping("/api/quiz")
public class QuizTemplateController {

    /**
     * GET /api/quiz/template
     * Download file Excel mẫu để import quiz
     */
    @GetMapping("/template")
    public ResponseEntity<byte[]> downloadTemplate() throws IOException {
        // Tạo workbook với try-with-resources để đảm bảo đóng resource
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try (Workbook workbook = new XSSFWorkbook()) {
            // Tạo các sheet mẫu
            createInstructionSheet(workbook);
            createSampleQuiz1(workbook);

            // Convert workbook thành byte array
            workbook.write(outputStream);
        } // workbook.close() được gọi tự động ở đây

        byte[] bytes = outputStream.toByteArray();
        
        // Chuẩn bị response với header download
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment", "quiz_template.xlsx");
        headers.setContentLength(bytes.length);
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }
    
    private void createInstructionSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("Hướng dẫn sử dụng");
        
        // Style cho header
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 14);
        headerStyle.setFont(headerFont);
        
        int rowNum = 0;
        
        // Tiêu đề
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("HƯỚNG DẪN SỬ DỤNG FILE EXCEL IMPORT QUIZ");
        titleCell.setCellStyle(headerStyle);
        
        rowNum++; // Dòng trống
        
        // Hướng dẫn
        String[] instructions = {
            "1. CẤU TRÚC FILE:",
            "   - Mỗi sheet trong file Excel = 1 quiz",
            "   - Tên sheet = Tên quiz",
            "   - Sheet có tên bắt đầu bằng 'Hướng dẫn' hoặc 'Template' sẽ bị bỏ qua",
            "",
            "2. CẤU TRÚC SHEET:",
            "   - Dòng 1: Header (Question | Answer)",
            "   - Các dòng tiếp theo: Câu hỏi và đáp án",
            "",
            "3. QUY TẮC:",
            "   - Cột Question: Ghi nội dung câu hỏi ở dòng đầu tiên",
            "   - Cột Answer: Ghi các đáp án (mỗi đáp án 1 dòng)",
            "   - Đáp án đúng: Thêm dấu * ở cuối (ví dụ: 'Ăn*')",
            "   - Các dòng đáp án của cùng 1 câu hỏi: Để trống ô Question",
            "   - Mỗi câu hỏi phải có ít nhất 2 đáp án",
            "   - Mỗi câu hỏi phải có ít nhất 1 đáp án đúng",
            "",
            "4. VÍ DỤ:",
            "   Xem sheet 'N5 Bài 1 - Từ vựng' để hiểu rõ hơn"
        };
        
        for (String instruction : instructions) {
            Row row = sheet.createRow(rowNum++);
            Cell cell = row.createCell(0);
            cell.setCellValue(instruction);
        }
        
        // Set column width
        sheet.setColumnWidth(0, 20000);
    }
    
    private void createSampleQuiz1(Workbook workbook) {
        Sheet sheet = workbook.createSheet("N5 Bài 1 - Từ vựng");
        
        // Style
        CellStyle headerStyle = createHeaderStyle(workbook);
        
        // Header
        Row headerRow = sheet.createRow(0);
        Cell cell1 = headerRow.createCell(0);
        cell1.setCellValue("Question");
        cell1.setCellStyle(headerStyle);
        
        Cell cell2 = headerRow.createCell(1);
        cell2.setCellValue("Answer");
        cell2.setCellStyle(headerStyle);
        
        // Data
        Object[][] data = {
            {"Nghĩa của từ 食べる (たべる) là gì?", "Ăn*"},
            {"", "Uống"},
            {"", "Ngủ"},
            {"", "Đi"},
            
            {"Cách đọc của 学校 là gì?", "がっこう*"},
            {"", "がこう"},
            {"", "がくこ"},
            {"", "かっこう"},
            
            {"Từ nào có nghĩa là 'Sách'?", "本 (ほん)*"},
            {"", "木 (き)"},
            {"", "元 (もと)"},
            {"", "体 (からだ)"}
        };
        
        int rowNum = 1;
        for (Object[] rowData : data) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue((String) rowData[0]);
            row.createCell(1).setCellValue((String) rowData[1]);
        }
        
        // Set column width
        sheet.setColumnWidth(0, 10000);
        sheet.setColumnWidth(1, 6000);
    }
    
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        
        return style;
    }
}

