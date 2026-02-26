package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseManagementDTO {
    private Integer courseID;
    private String title;
    private String description;
    private Boolean isHidden;
    private Boolean isSuggested;
    private LocalDateTime createdAt;
    private String imageUrl;
    private String createdByName; // Tên người tạo khóa học

    // Helper methods for template
    public String getStatusName() {
        if (isHidden != null && isHidden) {
            return "Ẩn";
        } else {
            return "Hiển thị";
        }
    }

    public String getSuggestedName() {
        if (isSuggested != null && isSuggested) {
            return "Được đề xuất";
        } else {
            return "Bình thường";
        }
    }

    public String getStatusColorClass() {
        if (isHidden != null && isHidden) {
            return "status-hidden";
        } else {
            return "status-visible";
        }
    }

    public String getSuggestedColorClass() {
        if (isSuggested != null && isSuggested) {
            return "status-suggested";
        } else {
            return "status-normal";
        }
    }

    public String getImageUrlOrDefault() {
        // Only allow course.png as valid image, everything else defaults to course.png
        return (imageUrl != null && !imageUrl.trim().isEmpty() && "course.png".equals(imageUrl.trim()))
            ? "/images/" + imageUrl.trim()
            : "/images/course.png"; // Default course image
    }

    /**
     * Truncate description for display
     */
    public String getShortDescription() {
        if (description == null || description.length() <= 100) {
            return description;
        }
        return description.substring(0, 100) + "...";
    }
}
