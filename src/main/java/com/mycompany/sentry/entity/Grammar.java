package com.mycompany.sentry.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "grammar")
@Data
public class Grammar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "GrammarID")
    private Integer grammarID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LessonID")
    @JsonIgnore
    private Lesson lesson;

    @Column(name = "Title")
    private String title;

    @Column(name = "Structure", columnDefinition = "TEXT")
    private String structure;

    @Column(name = "Meaning")
    private String meaning;

    @Column(name = "UsageText", columnDefinition = "TEXT")
    private String usage;

    @Column(name = "Example", columnDefinition = "TEXT")
    private String example;
}
