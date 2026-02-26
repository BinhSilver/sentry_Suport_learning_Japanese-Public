package com.mycompany.sentry.dto;

import com.mycompany.sentry.constant.AppConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendMessageRequest {
    @NotNull(message = "Conversation ID is required")
    private Integer conversationID;
    
    private Integer recipientID;
    
    @NotBlank(message = "Message content cannot be empty")
    @Size(min = AppConstants.MIN_MESSAGE_CONTENT_LENGTH, 
          max = AppConstants.MAX_MESSAGE_CONTENT_LENGTH, 
          message = "Message content must be between 1 and 5000 characters")
    private String content;
    
    @Pattern(regexp = "TEXT|IMAGE|FILE", message = "Message type must be TEXT, IMAGE, or FILE")
    private String type = "TEXT";
}
