package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "TeacherApplications")
@Data
public class TeacherApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ApplicationID")
    private Integer applicationID;
    
    @ManyToOne
    @JoinColumn(name = "UserID", nullable = false)
    private User user;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "Status")
    private ApplicationStatus status = ApplicationStatus.PENDING;
    
    @Column(name = "Certificate", length = 500, nullable = false)
    private String certificate;
    
    @Column(name = "SubmittedAt")
    private LocalDateTime submittedAt;
    
    @Column(name = "ReviewedAt")
    private LocalDateTime reviewedAt;
    
    @ManyToOne
    @JoinColumn(name = "ReviewedBy")
    private User reviewedBy;
    
    @Column(name = "RejectionReason", columnDefinition = "TEXT")
    private String rejectionReason;
    
    public enum ApplicationStatus {
        PENDING, APPROVED, REJECTED
    }
    
    @PrePersist
    protected void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}

