package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.LessonMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonMaterialRepository extends JpaRepository<LessonMaterial, Integer> {
    List<LessonMaterial> findByLesson(Lesson lesson);
    List<LessonMaterial> findByLesson_LessonID(Integer lessonID);
    List<LessonMaterial> findByLesson_LessonIDAndMaterialType(Integer lessonID, String materialType);
}

