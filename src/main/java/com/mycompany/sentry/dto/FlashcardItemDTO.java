package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashcardItemDTO {
    private Integer flashcardItemID;
    private Integer vocabID;
    private String note;
    private String frontContent;
    private String backContent;
    private String frontImage;
    private String backImage;
    private Integer orderIndex;
}

