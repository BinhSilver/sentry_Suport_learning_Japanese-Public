package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "userpremium")
@Data
@NoArgsConstructor
@AllArgsConstructor
@IdClass(UserPremiumId.class)  // ← Thêm dòng này
public class UserPremium {

    @Id
    @ManyToOne
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    @Id  // ← Thêm @Id cho field thứ hai
    @ManyToOne
    @JoinColumn(name = "PlanID", nullable = false)
    private PremiumPlans plan;

    private LocalDateTime startDate;

    private LocalDateTime endDate;
}
