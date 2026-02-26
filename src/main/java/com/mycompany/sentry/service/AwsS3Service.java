package com.mycompany.sentry.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Service
public class AwsS3Service {

    private final S3Client s3Client;
    private final String bucketName;
    private final String publicUrlPrefix;

    public AwsS3Service(@Value("${aws.accessKeyId}") String accessKeyId,
                        @Value("${aws.secretKey}") String secretKey,
                        @Value("${aws.region}") String region,
                        @Value("${aws.s3.bucket}") String bucketName) {
        this.bucketName = bucketName;
        this.publicUrlPrefix = String.format("https://%s.s3.%s.amazonaws.com/", bucketName, region);
        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKeyId, secretKey);
        this.s3Client = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .build();
    }

    public String uploadAvatar(MultipartFile file, Integer userId) throws IOException {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename())
                .map(StringUtils::getFilename)
                .filter(name -> !name.isBlank())
                .orElse("avatar");
        String extension = StringUtils.getFilenameExtension(originalFilename);
        String key = String.format("avatar/%d/%s%s",
                userId,
                UUID.randomUUID(),
                extension != null ? "." + extension : "");
        
        return uploadFile(file, key);
    }

    public String uploadFlashcardImage(MultipartFile file, Integer userId) throws IOException {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename())
                .map(StringUtils::getFilename)
                .filter(name -> !name.isBlank())
                .orElse("flashcard-image");
        String extension = StringUtils.getFilenameExtension(originalFilename);
        String key = String.format("flashcard/%d/%s%s",
                userId,
                UUID.randomUUID(),
                extension != null ? "." + extension : "");
        
        return uploadFile(file, key);
    }

    public String uploadCourseImage(MultipartFile file) throws IOException {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename())
                .map(StringUtils::getFilename)
                .filter(name -> !name.isBlank())
                .orElse("course-image");
        String extension = StringUtils.getFilenameExtension(originalFilename);
        String key = String.format("course/%s%s",
                UUID.randomUUID(),
                extension != null ? "." + extension : "");
        
        return uploadFile(file, key);
    }

    public String uploadCertificate(MultipartFile file, Integer userId) throws IOException {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename())
                .map(StringUtils::getFilename)
                .filter(name -> !name.isBlank())
                .orElse("certificate");
        String extension = StringUtils.getFilenameExtension(originalFilename);
        String key = String.format("certificates/%d/%s%s",
                userId,
                UUID.randomUUID(),
                extension != null ? "." + extension : ".pdf");
        
        return uploadFile(file, key);
    }

    public String uploadLessonVideo(MultipartFile file, Integer lessonId) throws IOException {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename())
                .map(StringUtils::getFilename)
                .filter(name -> !name.isBlank())
                .orElse("lesson-video");
        String extension = StringUtils.getFilenameExtension(originalFilename);
        String key = String.format("course/lesson/%d/%s%s",
                lessonId,
                UUID.randomUUID(),
                extension != null ? "." + extension : "");
        
        // Determine content type based on extension
        String contentType = file.getContentType();
        if (contentType == null || contentType.equals("application/octet-stream")) {
            if (extension != null) {
                switch (extension.toLowerCase()) {
                    case "mp4":
                        contentType = "video/mp4";
                        break;
                    case "webm":
                        contentType = "video/webm";
                        break;
                    case "ogg":
                    case "ogv":
                        contentType = "video/ogg";
                        break;
                    case "mov":
                        contentType = "video/quicktime";
                        break;
                    case "avi":
                        contentType = "video/x-msvideo";
                        break;
                    default:
                        contentType = "video/mp4"; // Default to mp4
                }
            }
        }
        
        return uploadFileWithContentType(file, key, contentType);
    }
    
    private String uploadFileWithContentType(MultipartFile file, String key, String contentType) throws IOException {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                // Add cache control for better video streaming
                .cacheControl("max-age=31536000") // 1 year
                .build();

        s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        
        return publicUrlPrefix + key;
    }

    private String uploadFile(MultipartFile file, String key) throws IOException {
        // Bỏ ACL vì bucket không cho phép ACLs (bucket mới từ 2023)
        // Thay vào đó, cần cấu hình bucket policy để public read
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(Optional.ofNullable(file.getContentType()).orElse("application/octet-stream"))
                // Không set ACL - bucket sẽ dùng bucket policy
                .build();

        s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        
        return publicUrlPrefix + key;
    }

    /**
     * Delete a file from S3 by its full URL
     * @param s3Url Full S3 URL (e.g., https://bucket.s3.region.amazonaws.com/key)
     */
    public void deleteFileByUrl(String s3Url) {
        if (s3Url == null || s3Url.isEmpty()) {
            return;
        }

        try {
            System.out.println("=== deleteFileByUrl called ===");
            System.out.println("URL to delete: " + s3Url);
            System.out.println("Bucket prefix: " + publicUrlPrefix);
            
            // Extract key from URL
            // Format: https://bucket.s3.region.amazonaws.com/key
            if (s3Url.startsWith(publicUrlPrefix)) {
                String key = s3Url.substring(publicUrlPrefix.length());
                System.out.println("Extracted key: " + key);
                deleteFile(key);
            } else {
                System.err.println("Warning: URL does not match bucket prefix: " + s3Url);
                System.err.println("Expected prefix: " + publicUrlPrefix);
            }
        } catch (Exception e) {
            System.err.println("Warning: Could not delete S3 file: " + s3Url);
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Delete a file from S3 by its key
     * @param key S3 object key (e.g., "course/uuid.jpg")
     */
    public void deleteFile(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }

        try {
            software.amazon.awssdk.services.s3.model.DeleteObjectRequest deleteRequest = 
                software.amazon.awssdk.services.s3.model.DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            s3Client.deleteObject(deleteRequest);
            System.out.println("✅ Deleted S3 file: " + key);
        } catch (Exception e) {
            System.err.println("Warning: Could not delete S3 file: " + key);
            System.err.println("Error: " + e.getMessage());
        }
    }

    /**
     * Delete all files in a folder (prefix) from S3
     * @param folderPrefix Folder prefix (e.g., "course/lesson/25/")
     */
    public void deleteFolder(String folderPrefix) {
        if (folderPrefix == null || folderPrefix.isEmpty()) {
            return;
        }

        // Ensure prefix ends with /
        if (!folderPrefix.endsWith("/")) {
            folderPrefix += "/";
        }

        try {
            System.out.println("Deleting S3 folder: " + folderPrefix);
            
            // List all objects with this prefix
            software.amazon.awssdk.services.s3.model.ListObjectsV2Request listRequest = 
                software.amazon.awssdk.services.s3.model.ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix(folderPrefix)
                    .build();

            software.amazon.awssdk.services.s3.model.ListObjectsV2Response listResponse = 
                s3Client.listObjectsV2(listRequest);

            // Delete each object
            int deletedCount = 0;
            for (software.amazon.awssdk.services.s3.model.S3Object s3Object : listResponse.contents()) {
                deleteFile(s3Object.key());
                deletedCount++;
            }

            System.out.println("✅ Deleted " + deletedCount + " files from folder: " + folderPrefix);
        } catch (Exception e) {
            System.err.println("Warning: Could not delete S3 folder: " + folderPrefix);
            System.err.println("Error: " + e.getMessage());
        }
    }

    /**
     * Delete lesson folder by lesson ID
     * @param lessonId Lesson ID
     */
    public void deleteLessonFolder(Integer lessonId) {
        if (lessonId == null) {
            return;
        }
        
        String folderPrefix = String.format("course/lesson/%d/", lessonId);
        deleteFolder(folderPrefix);
    }

    @PreDestroy
    public void close() {
        s3Client.close();
    }
}

