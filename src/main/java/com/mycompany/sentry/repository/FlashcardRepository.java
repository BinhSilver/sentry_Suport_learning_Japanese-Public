package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Flashcard;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FlashcardRepository extends JpaRepository<Flashcard, Integer> {
    
    List<Flashcard> findByUser(User user);
    
    List<Flashcard> findByUser_UserID(Integer userID);
    
    List<Flashcard> findByIsPublicTrue();
    
    List<Flashcard> findByIsPublicTrueOrderByCreatedAtDesc();
    
    @Query("SELECT f FROM Flashcard f LEFT JOIN FETCH f.items WHERE f.flashcardID = :id")
    Optional<Flashcard> findByIdWithItems(@Param("id") Integer id);
    
    @Query("SELECT f FROM Flashcard f LEFT JOIN FETCH f.user LEFT JOIN FETCH f.items WHERE f.flashcardID = :id")
    Optional<Flashcard> findByIdWithUserAndItems(@Param("id") Integer id);
    
    @Query("SELECT f FROM Flashcard f WHERE LOWER(f.title) LIKE LOWER(concat('%', :keyword, '%')) AND f.isPublic = true")
    List<Flashcard> searchPublicByTitle(@Param("keyword") String keyword);
    
    @Query("SELECT f FROM Flashcard f WHERE LOWER(f.title) LIKE LOWER(concat('%', :keyword, '%')) AND f.user.userID = :userID")
    List<Flashcard> searchByUserAndTitle(@Param("userID") Integer userID, @Param("keyword") String keyword);
}

