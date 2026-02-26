package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckChatPermissionResponse {
    private Boolean canChat;
    private String message;
    private Integer conversationID;
}

