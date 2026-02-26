package com.mycompany.sentry.dto;

import lombok.Data;
import java.util.List;

@Data
public class FeedbackListResponse {
    private List<FeedbackResponse> feedbacks;
    private int currentPage;
    private int totalPages;
    private long totalElements;
    private boolean hasNext;
    private boolean hasPrevious;
}
