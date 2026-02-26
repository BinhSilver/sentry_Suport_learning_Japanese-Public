package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "Feedbacks")
@Data
public class Feedback {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "FeedbackID")
    private Integer feedbackID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CourseID")
    private Course course;

    @Column(name = "Content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "CreatedAt")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "UpdatedAt")
    private LocalDateTime updatedAt;

    @Column(name = "Rating")
    private Integer rating = 5;

    @OneToMany(mappedBy = "feedback", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FeedbackVote> votes;

    // Helper methods
    public int getLikeCount() {
        if (votes == null) return 0;
        return (int) votes.stream().filter(vote -> vote.getVoteType() == 1).count();
    }

    public int getDislikeCount() {
        if (votes == null) return 0;
        return (int) votes.stream().filter(vote -> vote.getVoteType() == -1).count();
    }

    public FeedbackVote getUserVote(Integer userId) {
        if (votes == null || userId == null) return null;
        return votes.stream()
                .filter(vote -> vote.getUser().getUserID().equals(userId))
                .findFirst()
                .orElse(null);
    }
}
