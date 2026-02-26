package com.mycompany.sentry.util;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Utility class để tạo file Excel mẫu cho import quiz
 * Chạy main method để generate file template
 */
public class ExcelTemplateGenerator {

    public static void main(String[] args) {
        try {
            createQuizTemplate("src/main/resources/static/templates/quiz_template.xlsx");
            System.out.println("File Excel mẫu đã được tạo thành công!");
        } catch (IOException e) {
            System.err.println("Lỗi khi tạo file Excel: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void createQuizTemplate(String filePath) throws IOException {
        Workbook workbook = new XSSFWorkbook();

        // Sheet 1: Hướng dẫn sử dụng
        createInstructionSheet(workbook);

        // Sheet 2: Quiz mẫu
        createSampleQuiz1(workbook);

        // Ghi file
        try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
            workbook.write(fileOut);
        }

        workbook.close();
    }

    private static void createInstructionSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("Hướng dẫn sử dụng");
        
        // Style cho header
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 14);
        headerStyle.setFont(headerFont);
        
        // Style cho text thường
        CellStyle normalStyle = workbook.createCellStyle();
        normalStyle.setWrapText(true);
        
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
            "4. LƯU Ý:",
            "   - File phải có định dạng .xlsx",
            "   - Thời gian làm bài mặc định: 30 giây/câu",
            "   - Chọn Lesson trước khi upload file",
        };
        
        for (String instruction : instructions) {
            Row row = sheet.createRow(rowNum++);
            Cell cell = row.createCell(0);
            cell.setCellValue(instruction);
            cell.setCellStyle(normalStyle);
        }
        
        // Set column width
        sheet.setColumnWidth(0, 20000);
    }

    private static void createSampleQuiz1(Workbook workbook) {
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
            {"", "体 (からだ)"},
            
            {"行く (いく) có nghĩa là gì?", "Đi*"},
            {"", "Đến"},
            {"", "Về"},
            {"", "Ở"}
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

    private static CellStyle createHeaderStyle(Workbook workbook) {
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
