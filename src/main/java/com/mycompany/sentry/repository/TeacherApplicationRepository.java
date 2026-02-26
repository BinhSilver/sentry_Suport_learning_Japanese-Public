package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.TeacherApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherApplicationRepository extends JpaRepository<TeacherApplication, Integer> {
    
    @Query("SELECT ta FROM TeacherApplication ta LEFT JOIN FETCH ta.user LEFT JOIN FETCH ta.reviewedBy WHERE ta.status = :status AND ta.user.isActive = true ORDER BY ta.submittedAt DESC")
    List<TeacherApplication> findByStatusAndUserIsActiveTrue(@Param("status") TeacherApplication.ApplicationStatus status);
    
    @Query("SELECT ta FROM TeacherApplication ta LEFT JOIN FETCH ta.user LEFT JOIN FETCH ta.reviewedBy WHERE ta.user.userID = :userId ORDER BY ta.submittedAt DESC")
    List<TeacherApplication> findAllByUserIdOrderBySubmittedAtDesc(@Param("userId") Integer userId);
    
    default Optional<TeacherApplication> findLatestByUserId(Integer userId) {
        List<TeacherApplication> applications = findAllByUserIdOrderBySubmittedAtDesc(userId);
        return applications.isEmpty() ? Optional.empty() : Optional.of(applications.get(0));
    }
    
    @Query("SELECT ta FROM TeacherApplication ta WHERE ta.user.userID = :userId ORDER BY ta.submittedAt DESC")
    List<TeacherApplication> findByUserIdOrderBySubmittedAtDesc(@Param("userId") Integer userId);
    
    @Query("SELECT ta FROM TeacherApplication ta LEFT JOIN FETCH ta.user LEFT JOIN FETCH ta.reviewedBy WHERE ta.user.userID = :userId AND ta.status = 'APPROVED' ORDER BY ta.submittedAt DESC")
    Optional<TeacherApplication> findApprovedByUserId(@Param("userId") Integer userId);
    
    @Query("SELECT ta FROM TeacherApplication ta LEFT JOIN FETCH ta.user LEFT JOIN FETCH ta.reviewedBy WHERE ta.user.userID = :userId ORDER BY ta.submittedAt DESC")
    List<TeacherApplication> findByUserUserIDOrderBySubmittedAtDesc(@Param("userId") Integer userId);
}

