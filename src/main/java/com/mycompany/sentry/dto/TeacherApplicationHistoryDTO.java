package com.mycompany.sentry.dto;

import com.mycompany.sentry.entity.TeacherApplication;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeacherApplicationHistoryDTO {
    private Integer applicationId;
    private Integer version; // Số thứ tự (1, 2, 3...)
    private TeacherApplication.ApplicationStatus status;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private String reviewedByName;
    private String rejectionReason;
    private String certificateURL;
}

