package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.ChatMessageDTO;
import com.mycompany.sentry.dto.CheckChatPermissionResponse;
import com.mycompany.sentry.dto.ConversationDTO;
import com.mycompany.sentry.entity.Conversation;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API Controller cho Chat
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Lấy danh sách conversations
     */
    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationDTO>> getConversations(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Integer userId = userDetails.getUser().getUserID();
        List<ConversationDTO> conversations = chatService.getConversations(userId);
        return ResponseEntity.ok(conversations);
    }

    /**
     * Lấy tin nhắn trong conversation (có phân trang)
     */
    @GetMapping("/messages/{conversationId}")
    public ResponseEntity<Page<ChatMessageDTO>> getMessages(
            @PathVariable Integer conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Integer userId = userDetails.getUser().getUserID();
        Page<ChatMessageDTO> messages = chatService.getMessages(conversationId, userId, page, size);
        return ResponseEntity.ok(messages);
    }

    /**
     * Đếm tổng tin nhắn chưa đọc
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Integer userId = userDetails.getUser().getUserID();
        Long count = chatService.getUnreadCount(userId);
        return ResponseEntity.ok(count);
    }

    /**
     * Đánh dấu tin nhắn trong conversation là đã đọc
     */
    @PostMapping("/mark-read/{conversationId}")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Integer conversationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Integer userId = userDetails.getUser().getUserID();
        System.out.println("[ChatController] Received mark-read request for conversation " + conversationId + " by user " + userId);
        try {
            chatService.markAsRead(conversationId, userId);
            System.out.println("[ChatController] Successfully marked as read");
            
            // Gửi unread count update qua WebSocket (real-time)
            Long unreadCount = chatService.getUnreadCount(userId);
            messagingTemplate.convertAndSend(
                    "/queue/" + userId + "/unread-count",
                    unreadCount
            );
            
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            System.err.println("[ChatController] Error marking as read: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * Kiểm tra xem có thể chat với user khác không
     */
    @GetMapping("/check-can-chat/{otherUserId}")
    public ResponseEntity<CheckChatPermissionResponse> checkCanChat(
            @PathVariable Integer otherUserId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Integer userId = userDetails.getUser().getUserID();
        boolean canChat = chatService.canChat(userId, otherUserId);
        
        CheckChatPermissionResponse response = new CheckChatPermissionResponse();
        response.setCanChat(canChat);
        
        if (canChat) {
            try {
                Conversation conversation = chatService.getOrCreateConversation(userId, otherUserId);
                response.setConversationID(conversation.getConversationID());
                response.setMessage("You can chat with this user");
            } catch (Exception e) {
                response.setCanChat(false);
                response.setMessage(e.getMessage());
            }
        } else {
            response.setMessage("You do not have permission to chat with this user");
        }
        
        return ResponseEntity.ok(response);
    }
}

/**
 * Template Controller cho Chat Page
 */
@Controller
@RequiredArgsConstructor
class ChatViewController {

    private final UserRepository userRepository;
    private final ChatService chatService;

    /**
     * Render trang chat
     */
    @GetMapping("/chat")
    public String chatPage(
            @RequestParam(required = false) Integer userId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {
        
        Integer currentUserId = userDetails.getUser().getUserID();
        model.addAttribute("currentUserId", currentUserId);
        model.addAttribute("currentUser", userDetails.getUser());
        
        // Nếu có userId, kiểm tra quyền và lấy conversation
        if (userId != null) {
            User otherUser = userRepository.findById(userId).orElse(null);
            if (otherUser != null) {
                model.addAttribute("otherUser", otherUser);
                
                // Kiểm tra quyền chat
                boolean canChat = chatService.canChat(currentUserId, userId);
                if (canChat) {
                    try {
                        Conversation conversation = chatService.getOrCreateConversation(currentUserId, userId);
                        model.addAttribute("conversationId", conversation.getConversationID());
                    } catch (Exception e) {
                        model.addAttribute("error", e.getMessage());
                    }
                } else {
                    model.addAttribute("error", "You do not have permission to chat with this user");
                }
            }
        }
        
        return "Chat/chat";
    }
}
