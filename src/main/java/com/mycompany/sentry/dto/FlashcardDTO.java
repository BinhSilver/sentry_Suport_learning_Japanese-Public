package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashcardDTO {
    private Integer flashcardID;
    private Integer userID;
    private String userName;
    private String title;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isPublic;
    private String description;
    private String coverImage;
    private Integer lessonID;
    private String lessonTitle;
    private Integer itemCount;
    private List<FlashcardItemDTO> items;
    private Boolean isSaved;
}

