package com.mycompany.sentry.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FeedbackResponse {
    private Integer feedbackId;
    private Integer userId;
    private String userName;
    private String userAvatar;
    private Integer courseId;
    private String courseTitle;
    private Integer rating;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int likeCount;
    private int dislikeCount;
    private Integer userVote; // 1 for like, -1 for dislike, null for no vote
    private Boolean isOwner; // true if current user owns this feedback
}
