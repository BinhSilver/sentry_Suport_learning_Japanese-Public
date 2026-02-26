package com.mycompany.sentry.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseBrowseDTO {
    private Integer courseID;
    private String title;
    private String description;
    private String imageUrl;
    private LocalDateTime createdAt;
    private String createdByName;

    // Additional info for browse page
    private Double averageRating;
    private Long enrollmentCount;

    // Calculated Bayesian rating for sorting
    private Double bayesianRating;

    public CourseBrowseDTO(Integer courseID, String title, String description, String imageUrl,
                          LocalDateTime createdAt, String createdByName, Double averageRating,
                          Long enrollmentCount) {
        this.courseID = courseID;
        this.title = title;
        this.description = description;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.createdByName = createdByName;
        this.averageRating = averageRating;
        this.enrollmentCount = enrollmentCount;
        this.bayesianRating = calculateBayesianRating(averageRating, enrollmentCount);
    }

    /**
     * Calculate Bayesian rating to avoid bias for courses with few reviews
     * Formula: (total_votes * average_rating + prior_weight * prior_rating) / (total_votes + prior_weight)
     * Using prior_weight = 5 and prior_rating = 3.0
     */
    private Double calculateBayesianRating(Double averageRating, Long enrollmentCount) {
        if (averageRating == null) averageRating = 0.0;
        if (enrollmentCount == null) enrollmentCount = 0L;

        final double PRIOR_WEIGHT = 5.0;
        final double PRIOR_RATING = 3.0;

        return (enrollmentCount * averageRating + PRIOR_WEIGHT * PRIOR_RATING) / (enrollmentCount + PRIOR_WEIGHT);
    }
}
