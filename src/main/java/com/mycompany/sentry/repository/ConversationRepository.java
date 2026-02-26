package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Integer> {
    
    /**
     * Tìm conversation giữa 2 user (bất kể thứ tự)
     */
    @Query("SELECT c FROM Conversation c WHERE " +
           "(c.user1.userID = :user1Id AND c.user2.userID = :user2Id) OR " +
           "(c.user1.userID = :user2Id AND c.user2.userID = :user1Id)")
    Optional<Conversation> findByTwoUsers(@Param("user1Id") Integer user1Id, 
                                          @Param("user2Id") Integer user2Id);

    /**
     * Lấy danh sách conversations của user với JOIN FETCH để tối ưu performance
     */
    @Query("SELECT DISTINCT c FROM Conversation c " +
           "LEFT JOIN FETCH c.user1 " +
           "LEFT JOIN FETCH c.user2 " +
           "WHERE c.user1.userID = :userId OR c.user2.userID = :userId " +
           "ORDER BY c.createdAt DESC")
    List<Conversation> findConversationsByUserId(@Param("userId") Integer userId);
}
