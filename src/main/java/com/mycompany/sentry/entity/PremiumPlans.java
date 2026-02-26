package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;

@Entity
@Table(name = "premiumplans")
@Data
public class PremiumPlans {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer planID;

    private String planName;

    private BigDecimal price;

    private Integer durationInMonths;

    private String description;
}