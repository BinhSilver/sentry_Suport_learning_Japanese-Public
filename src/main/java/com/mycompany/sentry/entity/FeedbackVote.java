package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "FeedbackVotes")
@Data
public class FeedbackVote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VoteID")
    private Integer voteID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FeedbackID")
    private Feedback feedback;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID")
    private User user;

    @Column(name = "VoteType")
    private Integer voteType; // 1 for like, -1 for dislike
}
