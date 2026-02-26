package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Kanji;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.repository.KanjiRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class KanjiService {

    @Autowired
    private KanjiRepository kanjiRepository;

    @Transactional(readOnly = true, propagation = org.springframework.transaction.annotation.Propagation.SUPPORTS)
    public List<Kanji> findByLesson(Lesson lesson) {
        return kanjiRepository.findByLesson(lesson);
    }

    public List<Kanji> findByLessonId(Integer lessonId) {
        return kanjiRepository.findByLesson_LessonID(lessonId);
    }

    public Optional<Kanji> findById(Integer id) {
        return kanjiRepository.findById(id);
    }

    public List<Kanji> findAll() {
        return kanjiRepository.findAll();
    }

    public Kanji save(Kanji kanji) {
        return kanjiRepository.save(kanji);
    }

    public void delete(Integer id) {
        kanjiRepository.deleteById(id);
    }
}

