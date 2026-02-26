package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Integer> {
    
    /**
     * Phân trang tin nhắn trong conversation, sắp xếp theo thời gian gửi (mới nhất trước)
     */
    @EntityGraph(attributePaths = "sender")
    Page<Message> findByConversationConversationIDOrderBySentAtDesc(
            Integer conversationId,
            Pageable pageable);

    /**
     * Lấy tin nhắn mới nhất cho danh sách conversation
     */
    @Query("""
            SELECT m FROM Message m
            JOIN FETCH m.sender
            WHERE m.conversation.conversationID IN :conversationIds
              AND m.sentAt = (
                SELECT MAX(m2.sentAt) FROM Message m2
                WHERE m2.conversation.conversationID = m.conversation.conversationID
              )
            """)
    List<Message> findLatestMessagesForConversations(@Param("conversationIds") List<Integer> conversationIds);

    /**
     * Đếm unread cho danh sách conversation
     */
    @Query("""
            SELECT m.conversation.conversationID AS conversationId, COUNT(m) AS unreadCount
            FROM Message m
            WHERE m.conversation.conversationID IN :conversationIds
              AND m.isRead = false
              AND m.sender.userID <> :userId
            GROUP BY m.conversation.conversationID
            """)
    List<Object[]> countUnreadForConversations(@Param("conversationIds") List<Integer> conversationIds,
                                               @Param("userId") Integer userId);

    /**
     * Đếm tổng số tin nhắn chưa đọc của user
     */
    @Query("SELECT COUNT(m) FROM Message m " +
           "JOIN m.conversation c " +
           "WHERE m.isRead = false " +
           "AND m.sender.userID != :userId " +
           "AND (c.user1.userID = :userId OR c.user2.userID = :userId)")
    Long countUnreadMessages(@Param("userId") Integer userId);

    /**
     * Đếm tin nhắn chưa đọc trong một conversation cụ thể
     */
    @Query("SELECT COUNT(m) FROM Message m " +
           "WHERE m.conversation.conversationID = :conversationId " +
           "AND m.isRead = false " +
           "AND m.sender.userID != :userId")
    Long countUnreadInConversation(@Param("conversationId") Integer conversationId, 
                                    @Param("userId") Integer userId);

    /**
     * Đánh dấu tất cả tin nhắn trong conversation là đã đọc
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE Messages SET IsRead = 1 " +
           "WHERE ConversationID = :conversationId " +
           "AND SenderID != :userId " +
           "AND IsRead = 0", nativeQuery = true)
    int markAsRead(@Param("conversationId") Integer conversationId, 
                   @Param("userId") Integer userId);

    /**
     * Lấy tin nhắn mới nhất trong conversation
     */
    @Query("SELECT m FROM Message m " +
           "WHERE m.conversation.conversationID = :conversationId " +
           "ORDER BY m.sentAt DESC")
    List<Message> findLatestMessageByConversation(@Param("conversationId") Integer conversationId);
}
