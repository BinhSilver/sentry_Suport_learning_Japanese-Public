package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConversationDTO {
    private Integer conversationID;
    private UserInfoDTO otherUser;
    private ChatMessageDTO lastMessage;
    private Long unreadCount;
    private LocalDateTime createdAt;
}

