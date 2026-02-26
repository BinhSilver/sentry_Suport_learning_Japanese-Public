package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Vocabulary;
import com.mycompany.sentry.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VocabularyRepository extends JpaRepository<Vocabulary, Integer> {
    List<Vocabulary> findByLesson(Lesson lesson);

    List<Vocabulary> findByLesson_LessonID(Integer lessonID);
}


