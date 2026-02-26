package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDTO {
    private Integer messageID;
    private Integer conversationID;
    private Integer senderID;
    private String senderName;
    private String senderAvatar;
    private String content;
    private String type;
    private Boolean isRead;
    private Boolean isRecall;
    private LocalDateTime sentAt;
}

