package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.PremiumPlans;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PremiumPlansRepository extends JpaRepository<PremiumPlans, Integer> {

    Optional<PremiumPlans> findByPlanID(Integer planID);

    List<PremiumPlans> findAllByOrderByPriceAsc();

    List<PremiumPlans> findAllByOrderByDurationInMonthsAsc();

    /**
     * Lấy ID cao nhất hiện tại
     */
    @Query(value = "SELECT COALESCE(MAX(PlanID), 0) FROM PremiumPlans", nativeQuery = true)
    Integer getMaxPlanID();
}

