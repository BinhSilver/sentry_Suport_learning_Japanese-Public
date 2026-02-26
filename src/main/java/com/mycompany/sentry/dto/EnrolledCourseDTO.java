package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnrolledCourseDTO {
    private Integer courseId;
    private String title;
    private String description;
    private String imageUrl;
    private String teacherName;
    private String teacherAvatar;
    private Integer totalLessons;
    private Integer completedLessons;
    private Integer completionPercent;
    private LocalDateTime enrolledAt;
    private boolean isCompleted;
}
