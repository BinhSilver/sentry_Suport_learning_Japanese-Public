package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VoteRequest {

    @NotNull(message = "Vote type is required")
    private Integer voteType; // 1 for like, -1 for dislike
}
