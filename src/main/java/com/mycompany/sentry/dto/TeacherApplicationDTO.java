package com.mycompany.sentry.dto;

import com.mycompany.sentry.entity.TeacherApplication;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeacherApplicationDTO {
    private Integer applicationId;
    private Integer userId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String japaneseLevel;
    private String certificateURL;
    private LocalDateTime submittedAt;
    private TeacherApplication.ApplicationStatus status;
    private String rejectionReason;
    private LocalDateTime reviewedAt;
    private String reviewedByName;
}

