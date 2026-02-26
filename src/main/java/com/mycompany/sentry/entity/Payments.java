package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Payments")
@Data
public
class Payments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer paymentID;

    @ManyToOne
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "PlanID", nullable = false)
    private PremiumPlans plan;

    private LocalDateTime paymentDate;

    private String responseCode;

    private String status;

    @Column(name = "OrderCode")
    private Long orderCode;

    @Column(name = "AmountPaid", precision = 10, scale = 2, nullable = false)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Column(name = "PlanNameSnapshot", length = 100, nullable = false)
    private String planNameSnapshot = "";

    @Column(name = "DurationSnapshot", nullable = false)
    private Integer durationSnapshot = 1;
}