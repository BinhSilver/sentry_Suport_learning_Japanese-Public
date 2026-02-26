package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.FlashcardItem;
import com.mycompany.sentry.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FlashcardItemRepository extends JpaRepository<FlashcardItem, Integer> {
    
    List<FlashcardItem> findByFlashcard(Flashcard flashcard);
    
    List<FlashcardItem> findByFlashcard_FlashcardIDOrderByOrderIndexAsc(Integer flashcardID);
    
    void deleteByFlashcard(Flashcard flashcard);
}

