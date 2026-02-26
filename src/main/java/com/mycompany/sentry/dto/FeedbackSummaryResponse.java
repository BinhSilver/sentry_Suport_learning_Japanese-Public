package com.mycompany.sentry.dto;

import lombok.Data;

@Data
public class FeedbackSummaryResponse {
    private Integer courseId;
    private Double averageRating;
    private Long totalFeedbacks;
    private int[] ratingDistribution; // array of 5 elements, index 0 = 1 star, index 4 = 5 stars
    private Double percentage; // percentage of 5-star ratings
}
