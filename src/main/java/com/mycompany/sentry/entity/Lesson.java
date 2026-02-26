package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Entity
@Table(name = "lessons")
@Data
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LessonID")
    private Integer lessonID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CourseID", referencedColumnName = "CourseID")
    private Course course;

    @Column(name = "Title")
    private String title;

    @Column(name = "Description", length = 1000)
    private String description;

    @Column(name = "IsHidden")
    private Boolean isHidden = false;

    @Column(name = "StudyStatus")
    private Integer studyStatus = 0;

    // File material
    @Column(name = "FileUrl", columnDefinition = "TEXT")
    private String fileUrl;

    @Column(name = "FileName")
    private String fileName;

    @Column(name = "FileSize")
    private Long fileSize;

    // Video link
    @Column(name = "VideoUrl", columnDefinition = "TEXT")
    private String videoUrl;

//    // Video file upload path
//    @Column(name = "VideoPath", columnDefinition = "TEXT")
//    private String videoPath;

    // CHILD ENTITIES
    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Vocabulary> vocabularies;

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Kanji> kanjis;

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Grammar> grammars;

    @OneToMany(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<Quiz> quizzes;
}
