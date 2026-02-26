package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.ChatMessageDTO;
import com.mycompany.sentry.dto.SendMessageRequest;
import com.mycompany.sentry.entity.Message;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * WebSocket Controller cho realtime chat
 */
@Controller
public class WebSocketChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private UserRepository userRepository;

    /**
     * Nhận tin nhắn từ client và gửi realtime
     * Client gửi đến: /app/chat.send
     */
    @MessageMapping("/chat.send")
    public void sendMessage(@Payload SendMessageRequest request, Principal principal) {
        try {
            // Lấy thông tin user từ principal
            String email = principal.getName();
            User sender = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));

            // Lưu tin nhắn vào database
            Message message = chatService.sendMessage(
                    request.getConversationID(),
                    sender.getUserID(),
                    request.getContent(),
                    request.getType()
            );

            // Convert to DTO
            ChatMessageDTO messageDTO = new ChatMessageDTO();
            messageDTO.setMessageID(message.getMessageID());
            messageDTO.setConversationID(message.getConversation().getConversationID());
            messageDTO.setSenderID(sender.getUserID());
            messageDTO.setSenderName(sender.getFullName());
            messageDTO.setSenderAvatar(sender.getAvatar());
            messageDTO.setContent(message.getContent());
            messageDTO.setType(message.getType());
            messageDTO.setIsRead(message.getIsRead());
            messageDTO.setIsRecall(message.getIsRecall());
            messageDTO.setSentAt(message.getSentAt());

            // Xác định recipient
            Integer recipientId = request.getRecipientID();
            if (recipientId == null) {
                // Lấy recipient từ conversation
                var conversation = message.getConversation();
                recipientId = conversation.getUser1().getUserID().equals(sender.getUserID())
                        ? conversation.getUser2().getUserID()
                        : conversation.getUser1().getUserID();
            }

            // Gửi tin nhắn realtime đến recipient
            messagingTemplate.convertAndSend(
                    "/queue/" + recipientId + "/messages",
                    messageDTO
            );

            // Gửi lại cho sender để confirm
            messagingTemplate.convertAndSend(
                    "/queue/" + sender.getUserID() + "/messages",
                    messageDTO
            );

            // Gửi unread count update cho recipient (real-time)
            Long unreadCount = chatService.getUnreadCount(recipientId);
            messagingTemplate.convertAndSend(
                    "/queue/" + recipientId + "/unread-count",
                    unreadCount
            );

        } catch (Exception e) {
            // Log error
            System.err.println("[WebSocketChatController] Error sending message: " + e.getMessage());
            e.printStackTrace();
            
            // Send error message back to sender using userId
            try {
                String email = principal.getName();
                User sender = userRepository.findByEmail(email).orElse(null);
                if (sender != null) {
                    messagingTemplate.convertAndSend(
                            "/queue/" + sender.getUserID() + "/errors",
                            "Error sending message: " + e.getMessage()
                    );
                }
            } catch (Exception ex) {
                System.err.println("[WebSocketChatController] Failed to send error message: " + ex.getMessage());
            }
        }
    }

    /**
     * Xử lý typing indicator
     * Client gửi đến: /app/chat.typing
     */
    @MessageMapping("/chat.typing")
    public void handleTyping(@Payload SendMessageRequest request, Principal principal) {
        try {
            String email = principal.getName();
            User sender = userRepository.findByEmail(email).orElse(null);
            
            if (sender != null && request.getRecipientID() != null) {
                // Gửi typing indicator đến recipient
                messagingTemplate.convertAndSend(
                        "/queue/" + request.getRecipientID() + "/typing",
                        sender.getFullName() + " is typing..."
                );
            }
        } catch (Exception e) {
            // Ignore typing errors
        }
    }

    /**
     * Client request unread count
     * Client gửi đến: /app/chat.unread-count (body có thể rỗng hoặc null)
     */
    @MessageMapping("/chat.unread-count")
    public void requestUnreadCount(Principal principal) {
        try {
            String email = principal.getName();
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            
            Integer userId = user.getUserID();
            Long unreadCount = chatService.getUnreadCount(userId);
            
            // Gửi unread count về cho client
            messagingTemplate.convertAndSend(
                    "/queue/" + userId + "/unread-count",
                    unreadCount
            );
        } catch (Exception e) {
            System.err.println("[WebSocketChatController] Error getting unread count: " + e.getMessage());
        }
    }
}

