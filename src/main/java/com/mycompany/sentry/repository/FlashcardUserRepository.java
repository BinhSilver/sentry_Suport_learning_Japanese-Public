package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Flashcard;
import com.mycompany.sentry.entity.FlashcardUser;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FlashcardUserRepository extends JpaRepository<FlashcardUser, Long> {

    boolean existsByUserIdAndFlashcardId(Integer userId, Integer flashcardId);

    List<FlashcardUser> findByUserId(Integer userId);

    List<FlashcardUser> findByFlashcardId(Integer flashcardId);

    void deleteByUserIdAndFlashcardId(Integer userId, Integer flashcardId);
}
