package com.mycompany.sentry.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Utility class để xử lý upload, download và delete file
 * Hỗ trợ lưu trữ file cho Lessons và Courses
 */
public class FileStorageUtil {

    // Thư mục gốc để lưu file upload
    private static final String UPLOAD_DIR = "uploads";
    private static final String LESSONS_DIR = "lessons";
    private static final String COURSES_DIR = "courses";

    // Định dạng file được phép upload cho lessons
    private static final String[] ALLOWED_LESSON_EXTENSIONS = {".pdf", ".docx", ".mp4", ".doc", ".txt"};
    
    // Định dạng image được phép upload cho courses
    private static final String[] ALLOWED_IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".gif", ".webp"};
    
    // Dung lượng tối đa: 50MB cho files, 10MB cho images
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB in bytes
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB in bytes

    /**
     * Lưu file upload vào thư mục lessons/{courseId}/
     * @param file File cần upload
     * @param courseId ID của course
     * @return Đường dẫn file đã lưu (relative path)
     * @throws IOException Nếu có lỗi khi lưu file
     * @throws IllegalArgumentException Nếu file không hợp lệ
     */
    public static String saveLessonFile(MultipartFile file, Integer courseId) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        // Validate file
        validateFile(file);

        // Tạo thư mục nếu chưa tồn tại
        Path uploadPath = Paths.get(UPLOAD_DIR, LESSONS_DIR, courseId.toString());
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Tạo tên file unique để tránh trùng lặp
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + extension;

        // Lưu file
        Path filePath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Trả về relative path để lưu vào database
        return Paths.get(LESSONS_DIR, courseId.toString(), uniqueFilename).toString().replace("\\", "/");
    }

    /**
     * Lưu image upload vào thư mục courses/
     * @param file Image file cần upload
     * @return Đường dẫn file đã lưu (relative path)
     * @throws IOException Nếu có lỗi khi lưu file
     * @throws IllegalArgumentException Nếu file không hợp lệ
     */
    public static String saveCourseFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        // Validate image file
        validateImageFile(file);

        // Tạo thư mục nếu chưa tồn tại
        Path uploadPath = Paths.get(UPLOAD_DIR, COURSES_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Tạo tên file unique
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + extension;

        // Lưu file
        Path filePath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Trả về relative path
        return Paths.get(COURSES_DIR, uniqueFilename).toString().replace("\\", "/");
    }

    /**
     * Xóa file từ hệ thống
     * @param filePath Đường dẫn file (relative path từ database)
     * @return true nếu xóa thành công, false nếu file không tồn tại
     */
    public static boolean deleteFile(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }

        try {
            Path fullPath = Paths.get(UPLOAD_DIR, filePath);
            if (Files.exists(fullPath)) {
                Files.delete(fullPath);
                return true;
            }
        } catch (IOException e) {
            // Log error nhưng không throw exception
            System.err.println("Error deleting file: " + filePath + " - " + e.getMessage());
        }
        return false;
    }

    /**
     * Lấy đường dẫn đầy đủ của file để download
     * @param filePath Đường dẫn relative từ database
     * @return Đường dẫn đầy đủ
     */
    public static Path getFilePath(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }
        return Paths.get(UPLOAD_DIR, filePath);
    }

    /**
     * Validate file trước khi upload (cho lessons)
     * @param file File cần validate
     * @throws IllegalArgumentException Nếu file không hợp lệ
     */
    private static void validateFile(MultipartFile file) {
        // Kiểm tra file có rỗng không
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        // Kiểm tra dung lượng
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds maximum allowed size of 50MB");
        }

        // Kiểm tra định dạng
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("File name is null");
        }

        String extension = getFileExtension(originalFilename).toLowerCase();
        boolean isValidExtension = false;
        for (String allowedExt : ALLOWED_LESSON_EXTENSIONS) {
            if (extension.equals(allowedExt.toLowerCase())) {
                isValidExtension = true;
                break;
            }
        }

        if (!isValidExtension) {
            throw new IllegalArgumentException("File type not allowed. Allowed types: PDF, DOCX, DOC, MP4, TXT");
        }
    }
    
    /**
     * Validate image file trước khi upload (cho courses)
     * @param file Image file cần validate
     * @throws IllegalArgumentException Nếu file không hợp lệ
     */
    private static void validateImageFile(MultipartFile file) {
        // Kiểm tra file có rỗng không
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Image is empty");
        }

        // Kiểm tra dung lượng
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("Image size exceeds maximum allowed size of 10MB");
        }

        // Kiểm tra định dạng
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("File name is null");
        }

        String extension = getFileExtension(originalFilename).toLowerCase();
        boolean isValidExtension = false;
        for (String allowedExt : ALLOWED_IMAGE_EXTENSIONS) {
            if (extension.equals(allowedExt.toLowerCase())) {
                isValidExtension = true;
                break;
            }
        }

        if (!isValidExtension) {
            throw new IllegalArgumentException("Image type not allowed. Allowed types: JPG, JPEG, PNG, GIF, WEBP");
        }
    }

    /**
     * Lấy extension của file
     * @param filename Tên file
     * @return Extension (bao gồm dấu chấm)
     */
    private static String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex);
    }

    /**
     * Format file size thành string dễ đọc
     * @param sizeBytes Kích thước file tính bằng bytes
     * @return String đã format (e.g., "1.5 MB")
     */
    public static String formatFileSize(long sizeBytes) {
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        } else if (sizeBytes < 1024 * 1024) {
            return String.format("%.2f KB", sizeBytes / 1024.0);
        } else {
            return String.format("%.2f MB", sizeBytes / (1024.0 * 1024.0));
        }
    }
}

