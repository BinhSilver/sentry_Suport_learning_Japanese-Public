package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseSearchDTO {
    private Integer courseID;
    private String title;
    private String description;
    private Boolean isHidden;
    private Boolean isSuggested;
    private LocalDateTime createdAt;
    private String imageUrl;
}
