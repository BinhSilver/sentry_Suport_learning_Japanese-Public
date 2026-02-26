package com.mycompany.sentry.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "kanji")
@Data
public class Kanji {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "KanjiID")
    private Integer kanjiID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LessonID")
    @JsonIgnore
    private Lesson lesson;

    @Column(name = "KanjiChar")
    private String character;

    @Column(name = "Onyomi")
    private String onyomi;

    @Column(name = "Kunyomi")
    private String kunyomi;

    @Column(name = "Meaning")
    private String meaning;
}
