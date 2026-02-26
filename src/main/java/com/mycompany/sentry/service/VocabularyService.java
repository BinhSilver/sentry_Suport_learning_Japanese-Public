package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Vocabulary;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.repository.VocabularyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class VocabularyService {

    @Autowired
    private VocabularyRepository vocabularyRepository;

    public List<Vocabulary> findByLessonId(Integer lessonId) {
        return vocabularyRepository.findByLesson_LessonID(lessonId);
    }

    @Transactional(readOnly = true, propagation = org.springframework.transaction.annotation.Propagation.SUPPORTS)
    public List<Vocabulary> findByLesson(Lesson lesson) {
        return vocabularyRepository.findByLesson(lesson);
    }

    public Optional<Vocabulary> findById(Integer id) {
        return vocabularyRepository.findById(id);
    }

    public List<Vocabulary> findAll() {
        return vocabularyRepository.findAll();
    }

    public Vocabulary save(Vocabulary vocabulary) {
        return vocabularyRepository.save(vocabulary);
    }

    public void delete(Integer id) {
        vocabularyRepository.deleteById(id);
    }
}

