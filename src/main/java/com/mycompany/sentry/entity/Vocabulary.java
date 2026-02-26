package com.mycompany.sentry.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "Vocabulary")
@Data
public class Vocabulary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VocabID")
    private Integer vocabID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LessonID")
    @JsonIgnore
    private Lesson lesson;

    @Column(name = "Word")
    private String word;

    @Column(name = "Meaning")
    private String meaning;

    @Column(name = "Reading")
    private String reading;

    @Column(name = "Example", columnDefinition = "TEXT")
    private String example;

    @Column(name = "imagePath")
    private String imagePath;
}

