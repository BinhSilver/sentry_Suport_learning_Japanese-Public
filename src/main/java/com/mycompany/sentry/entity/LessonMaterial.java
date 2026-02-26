package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "LessonMaterials")
@Data
public class LessonMaterial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MaterialID")
    private Integer materialID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LessonID", nullable = false)
    private Lesson lesson;

    @Column(name = "MaterialType", length = 50, nullable = false)
    private String materialType;

    @Column(name = "FilePath", columnDefinition = "TEXT")
    private String filePath;
}

