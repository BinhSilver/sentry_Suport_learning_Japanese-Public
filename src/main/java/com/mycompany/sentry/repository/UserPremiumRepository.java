package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.UserPremium;
import com.mycompany.sentry.entity.UserPremiumId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface UserPremiumRepository extends JpaRepository<UserPremium, UserPremiumId> {

    // Count premium registrations this month - JPQL for MySQL
    @Query("SELECT COUNT(up) FROM UserPremium up " +
            "WHERE MONTH(up.startDate) = MONTH(CURRENT_DATE) " +
            "AND YEAR(up.startDate) = YEAR(CURRENT_DATE)")
    int countPremiumThisMonth();
}
