package com.mycompany.sentry.dto;

import lombok.Data;

@Data
public class FeedbackStatisticsDTO {
    private long totalFeedbacks;
    private double averageRating;
    private int[] ratingDistribution; // index 0 = 1 star, index 4 = 5 stars
    private long reportedFeedbacks;
    private long todaysFeedbacks;
    private long thisWeekFeedbacks;
    private long thisMonthFeedbacks;
}
