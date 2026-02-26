package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Integer> {

    // ===== SEARCH & FILTER =====
    List<Course> findByIsHidden(Boolean isHidden);
    List<Course> findByIsSuggested(Boolean isSuggested);
    List<Course> findByIsHiddenAndIsSuggested(Boolean isHidden, Boolean isSuggested);

    @Query("SELECT c FROM Course c WHERE LOWER(c.title) LIKE LOWER(concat('%', :keyword, '%'))")
    List<Course> searchByTitleContainingIgnoreCase(String keyword);

    @Query("SELECT c FROM Course c WHERE LOWER(c.title) LIKE LOWER(concat('%', :keyword, '%')) AND c.isHidden = false")
    List<Course> searchVisibleByTitleContainingIgnoreCase(String keyword);

    // ===== FETCH WITH CREATED BY =====
    @Query("SELECT c FROM Course c LEFT JOIN FETCH c.createdBy WHERE c.courseID = :id")
    Optional<Course> findByIdWithCreatedBy(@Param("id") Integer id);

    // ===== SUGGESTED / RECENT COURSES =====
    List<Course> findTop3ByIsHiddenFalseAndIsSuggestedTrueOrderByCreatedAtDesc();

    List<Course> findByIsHiddenFalseOrderByCreatedAtDesc();

    List<Course> findTop3ByIsHiddenFalseOrderByCreatedAtDesc();

    List<Course> findByCreatedBy(User user);

    long countByCreatedBy(User user);

}
