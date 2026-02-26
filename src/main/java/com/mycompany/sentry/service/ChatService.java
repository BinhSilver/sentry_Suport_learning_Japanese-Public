package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.ChatMessageDTO;
import com.mycompany.sentry.dto.ConversationDTO;
import com.mycompany.sentry.dto.UserInfoDTO;
import com.mycompany.sentry.entity.Conversation;
import com.mycompany.sentry.entity.Message;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.ConversationRepository;
import com.mycompany.sentry.repository.EnrollmentRepository;
import com.mycompany.sentry.repository.MessageRepository;
import com.mycompany.sentry.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    // Use constants from AppConstants instead of magic numbers
    private static final Integer STUDENT_ROLE_ID = AppConstants.ROLE_FREE_USER;
    private static final Integer TEACHER_ROLE_ID = AppConstants.ROLE_TEACHER;

    /**
     * Kiểm tra quyền chat giữa 2 user
     * Logic nghiệp vụ:
     * - Cấm chat với chính mình
     * - Cấm 2 Student (roleID=1) chat với nhau
     * - Cấm 2 Teacher (roleID=3) chat với nhau
     * - Student chỉ chat với Teacher của course đã enroll
     * - Teacher chỉ chat với Student đã enroll course của mình
     */
    public boolean canChat(Integer userId1, Integer userId2) {
        // Cấm chat với chính mình
        if (userId1.equals(userId2)) {
            return false;
        }

        User user1 = userRepository.findById(userId1).orElse(null);
        User user2 = userRepository.findById(userId2).orElse(null);

        if (user1 == null || user2 == null) {
            return false;
        }

        return canChat(user1, user2);
    }

    /**
     * Kiểm tra quyền chat giữa 2 user (overload với User objects để tránh query lại)
     * Sử dụng khi đã có User objects trong memory
     */
    public boolean canChat(User user1, User user2) {
        // Cấm chat với chính mình
        if (user1.getUserID().equals(user2.getUserID())) {
            return false;
        }

        Integer role1 = user1.getRoleID();
        Integer role2 = user2.getRoleID();

        // Cấm 2 Student chat với nhau
        if (STUDENT_ROLE_ID.equals(role1) && STUDENT_ROLE_ID.equals(role2)) {
            return false;
        }

        // Cấm 2 Teacher chat với nhau
        if (TEACHER_ROLE_ID.equals(role1) && TEACHER_ROLE_ID.equals(role2)) {
            return false;
        }

        // Nếu một trong hai là Student và một là Teacher
        // Kiểm tra xem Student có enroll course của Teacher không
        Integer studentId = null;
        Integer teacherId = null;

        if (STUDENT_ROLE_ID.equals(role1) && TEACHER_ROLE_ID.equals(role2)) {
            studentId = user1.getUserID();
            teacherId = user2.getUserID();
        } else if (TEACHER_ROLE_ID.equals(role1) && STUDENT_ROLE_ID.equals(role2)) {
            teacherId = user1.getUserID();
            studentId = user2.getUserID();
        } else {
            // Các role khác (Admin, Premium, Free) - cho phép chat
            return true;
        }

        // Query tối ưu: Check enrollment trong 1 query
        return enrollmentRepository.existsStudentEnrolledInTeacherCourse(studentId, teacherId);
    }

    /**
     * Lấy hoặc tạo conversation giữa 2 user
     */
    @Transactional
    public Conversation getOrCreateConversation(Integer userId1, Integer userId2) {
        // Kiểm tra quyền chat trước
        if (!canChat(userId1, userId2)) {
            throw new IllegalArgumentException("You do not have permission to chat with this user");
        }

        // Tìm conversation hiện có
        var existingConversation = conversationRepository.findByTwoUsers(userId1, userId2);
        if (existingConversation.isPresent()) {
            return existingConversation.get();
        }

        // Tạo conversation mới
        User user1 = userRepository.findById(userId1)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        User user2 = userRepository.findById(userId2)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Conversation conversation = new Conversation();
        conversation.setUser1(user1);
        conversation.setUser2(user2);
        conversation.setCreatedAt(LocalDateTime.now());

        return conversationRepository.save(conversation);
    }

    /**
     * Gửi tin nhắn
     */
    @Transactional
    public Message sendMessage(Integer conversationId, Integer senderId, String content, String type) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("Sender not found"));

        // Verify sender is part of the conversation
        if (!conversation.getUser1().getUserID().equals(senderId) &&
            !conversation.getUser2().getUserID().equals(senderId)) {
            throw new IllegalArgumentException("You are not part of this conversation");
        }

        // Xác định recipient
        Integer recipientId = conversation.getUser1().getUserID().equals(senderId)
                ? conversation.getUser2().getUserID()
                : conversation.getUser1().getUserID();

        // Kiểm tra quyền chat (double-check security)
        if (!canChat(senderId, recipientId)) {
            throw new IllegalArgumentException("You do not have permission to send messages in this conversation");
        }

        Message message = new Message();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setContent(content);
        message.setType(type != null ? type : "TEXT");
        message.setIsRead(false);
        message.setIsRecall(false);
        message.setSentAt(LocalDateTime.now());

        return messageRepository.save(message);
    }

    /**
     * Lấy tin nhắn với phân trang
     */
    public Page<ChatMessageDTO> getMessages(Integer conversationId, Integer userId, int page, int size) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        // Verify user is part of the conversation
        if (!conversation.getUser1().getUserID().equals(userId) &&
            !conversation.getUser2().getUserID().equals(userId)) {
            throw new IllegalArgumentException("You are not part of this conversation");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("sentAt").descending());
        Page<Message> messages = messageRepository
                .findByConversationConversationIDOrderBySentAtDesc(conversationId, pageable);

        return messages.map(msg -> convertToMessageDTO(msg, conversationId));
    }

    /**
     * Đánh dấu tin nhắn là đã đọc
     */
    @Transactional
    public void markAsRead(Integer conversationId, Integer userId) {
        // Xác minh user thuộc cuộc hội thoại, nếu không sẽ ném IllegalArgumentException
        getConversation(conversationId, userId);

        int updatedCount = messageRepository.markAsRead(conversationId, userId);
        System.out.println("[ChatService] Marked as read: " + updatedCount + " messages for conversation " + conversationId + " by user " + userId);
    }

    /**
     * Đếm tổng tin nhắn chưa đọc của user
     */
    public Long getUnreadCount(Integer userId) {
        return messageRepository.countUnreadMessages(userId);
    }

    /**
     * Lấy danh sách conversations của user
     * Filter chỉ những conversations hợp lệ theo business rules
     */
    public List<ConversationDTO> getConversations(Integer userId) {
        List<Conversation> conversations = conversationRepository.findConversationsByUserId(userId);

        if (conversations.isEmpty()) {
            return List.of();
        }

        List<Integer> conversationIds = conversations.stream()
                .map(Conversation::getConversationID)
                .collect(Collectors.toList());

        Map<Integer, Message> latestMessages = messageRepository
                .findLatestMessagesForConversations(conversationIds)
                .stream()
                .collect(Collectors.toMap(
                        message -> message.getConversation().getConversationID(),
                        message -> message,
                        (existing, replacement) -> existing));

        Map<Integer, Long> unreadCounts = messageRepository
                .countUnreadForConversations(conversationIds, userId)
                .stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row[0],
                        row -> (Long) row[1]));

        // Lấy currentUser từ conversations (đã có trong memory nhờ JOIN FETCH)
        User currentUser = conversations.stream()
                .flatMap(conv -> java.util.stream.Stream.of(conv.getUser1(), conv.getUser2()))
                .filter(user -> user.getUserID().equals(userId))
                .findFirst()
                .orElseGet(() -> userRepository.findById(userId).orElse(null));

        if (currentUser == null) {
            return List.of();
        }

        return conversations.stream()
                .filter(conv -> {
                    User otherUser = conv.getUser1().getUserID().equals(userId)
                            ? conv.getUser2()
                            : conv.getUser1();
                    // Sử dụng overload method với User objects đã có sẵn để tránh query lại
                    return canChat(currentUser, otherUser);
                })
                .map(conv -> {
                    User otherUser = conv.getUser1().getUserID().equals(userId)
                            ? conv.getUser2()
                            : conv.getUser1();

                    Message lastMessage = latestMessages.get(conv.getConversationID());
                    Long unreadCount = unreadCounts.getOrDefault(conv.getConversationID(), 0L);

                    ConversationDTO dto = new ConversationDTO();
                    dto.setConversationID(conv.getConversationID());
                    dto.setOtherUser(convertToUserInfoDTO(otherUser));
                    dto.setLastMessage(lastMessage != null ? convertToMessageDTO(lastMessage) : null);
                    dto.setUnreadCount(unreadCount);
                    dto.setCreatedAt(conv.getCreatedAt());

                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * Convert Message entity to ChatMessageDTO
     */
    private ChatMessageDTO convertToMessageDTO(Message message) {
        return convertToMessageDTO(message, message.getConversation().getConversationID());
    }

    /**
     * Convert Message entity to ChatMessageDTO (with conversationId parameter to avoid loading conversation)
     */
    private ChatMessageDTO convertToMessageDTO(Message message, Integer conversationId) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setMessageID(message.getMessageID());
        dto.setConversationID(conversationId);
        dto.setSenderID(message.getSender().getUserID());
        dto.setSenderName(message.getSender().getFullName());
        dto.setSenderAvatar(message.getSender().getAvatar());
        dto.setContent(message.getContent());
        dto.setType(message.getType());
        dto.setIsRead(message.getIsRead());
        dto.setIsRecall(message.getIsRecall());
        dto.setSentAt(message.getSentAt());
        return dto;
    }

    /**
     * Convert Message entity to ChatMessageDTO using pre-loaded sender User object (to avoid N+1 queries)
     */
    public ChatMessageDTO convertToMessageDTO(Message message, User sender) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setMessageID(message.getMessageID());
        dto.setConversationID(message.getConversation().getConversationID());
        dto.setSenderID(sender.getUserID());
        dto.setSenderName(sender.getFullName());
        dto.setSenderAvatar(sender.getAvatar());
        dto.setContent(message.getContent());
        dto.setType(message.getType());
        dto.setIsRead(message.getIsRead());
        dto.setIsRecall(message.getIsRecall());
        dto.setSentAt(message.getSentAt());
        return dto;
    }

    /**
     * Convert User entity to UserInfoDTO
     */
    private UserInfoDTO convertToUserInfoDTO(User user) {
        UserInfoDTO dto = new UserInfoDTO();
        dto.setUserID(user.getUserID());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setAvatar(user.getAvatar());
        dto.setRoleID(user.getRoleID());
        return dto;
    }

    /**
     * Lấy conversation theo ID (với kiểm tra quyền)
     */
    public Conversation getConversation(Integer conversationId, Integer userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        // Verify user is part of the conversation
        if (!conversation.getUser1().getUserID().equals(userId) &&
            !conversation.getUser2().getUserID().equals(userId)) {
            throw new IllegalArgumentException("You are not part of this conversation");
        }

        return conversation;
    }
}
