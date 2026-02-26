package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Grammar;
import com.mycompany.sentry.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GrammarRepository extends JpaRepository<Grammar, Integer> {
    List<Grammar> findByLesson(Lesson lesson);
}

