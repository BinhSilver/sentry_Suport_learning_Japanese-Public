package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Grammar;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.repository.GrammarRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GrammarService {

    @Autowired
    private GrammarRepository grammarRepository;

    @Transactional(readOnly = true, propagation = org.springframework.transaction.annotation.Propagation.SUPPORTS)
    public List<Grammar> findByLesson(Lesson lesson) {
        return grammarRepository.findByLesson(lesson);
    }
}
