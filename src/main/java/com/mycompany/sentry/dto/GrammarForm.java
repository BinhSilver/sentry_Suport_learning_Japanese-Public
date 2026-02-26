package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GrammarForm {
    @NotBlank(message = "Title is required")
    private String title;
    
    private String structure; // Cấu trúc ngữ pháp
    
    private String meaning; // Ý nghĩa
    
    private String usage; // Cách sử dụng
    
    private String example; // Ví dụ
}

