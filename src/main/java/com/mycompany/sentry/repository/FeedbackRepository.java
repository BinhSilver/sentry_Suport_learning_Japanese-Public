package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.Feedback;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Integer>, JpaSpecificationExecutor<Feedback> {

    List<Feedback> findByCourseOrderByCreatedAtDesc(Course course);

    Page<Feedback> findByCourse(Course course, Pageable pageable);

    Optional<Feedback> findByUserAndCourse(User user, Course course);

    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.course = :course")
    Double getAverageRatingByCourse(@Param("course") Course course);

    @Query("SELECT COUNT(f) FROM Feedback f WHERE f.course = :course")
    Long countByCourse(@Param("course") Course course);

    List<Feedback> findByUserOrderByCreatedAtDesc(User user);
}
