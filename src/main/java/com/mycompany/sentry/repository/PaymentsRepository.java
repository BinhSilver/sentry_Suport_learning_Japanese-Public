package com.mycompany.sentry.repository;

import com.mycompany.sentry.dto.TimeSeriesDTO;
import com.mycompany.sentry.entity.Payments;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentsRepository extends JpaRepository<Payments, Integer> {

    // Total revenue (sum of price where status indicates success) - Native MySQL
    @Query(value = "SELECT COALESCE(SUM(p.AmountPaid), 0) FROM Payments p " +
            "WHERE p.Status IN ('PAID', 'COMPLETED')", nativeQuery = true)
    BigDecimal getTotalRevenue();

    // Sum revenue by month (group by year-month) - Native MySQL
    @Query(value = "SELECT DATE_FORMAT(p.PaymentDate, '%Y-%m') AS period, SUM(p.AmountPaid) AS growth " +
            "FROM Payments p " +
            "WHERE p.Status IN ('PAID', 'COMPLETED') " +
            "GROUP BY DATE_FORMAT(p.PaymentDate, '%Y-%m') " +
            "ORDER BY DATE_FORMAT(p.PaymentDate, '%Y-%m')", nativeQuery = true)
    List<Object[]> sumRevenueByMonthRaw();

    default List<TimeSeriesDTO> sumRevenueByMonth() {
        return sumRevenueByMonthRaw().stream()
                .map(row -> new TimeSeriesDTO((String) row[0], (BigDecimal) row[1]))
                .toList();
    }

    // Sum revenue by year (group by year) - Native MySQL
    @Query(value = "SELECT YEAR(p.PaymentDate) AS period, SUM(p.AmountPaid) AS growth " +
            "FROM Payments p " +
            "WHERE p.Status IN ('PAID', 'COMPLETED') " +
            "GROUP BY YEAR(p.PaymentDate) " +
            "ORDER BY YEAR(p.PaymentDate)", nativeQuery = true)
    List<Object[]> sumRevenueByYearRaw();

    default List<TimeSeriesDTO> sumRevenueByYear() {
        return sumRevenueByYearRaw().stream()
                .map(row -> new TimeSeriesDTO(String.valueOf((Integer) row[0]), (BigDecimal) row[1]))
                .toList();
    }

    /**
     * Tìm payment theo orderCode
     */
    @Query("SELECT p FROM Payments p WHERE p.orderCode = :orderCode")
    Optional<Payments> findByOrderCode(@Param("orderCode") Long orderCode);
    
    /**
     * Tìm tất cả payment có status PAID hoặc COMPLETED
     */
    @Query("SELECT p FROM Payments p WHERE p.status = 'PAID' OR p.status = 'COMPLETED'")
    List<Payments> findByPaidStatus();

    // ===========================
    // STATUS COUNTS FOR DASHBOARD
    // ===========================

    // Completed/successful payments (PAID or COMPLETED)
    @Query("SELECT COUNT(p) FROM Payments p WHERE p.status IN ('PAID', 'COMPLETED')")
    long countSuccessfulPayments();

    // Pending payments
    @Query("SELECT COUNT(p) FROM Payments p WHERE p.status = 'PENDING'")
    long countPendingPayments();

    // Failed / cancelled / other non-success statuses
    @Query("SELECT COUNT(p) FROM Payments p WHERE p.status NOT IN ('PENDING', 'PAID', 'COMPLETED')")
    long countFailedPayments();

    // Get all payments with pagination, ordered by paymentDate DESC
    Page<Payments> findAllByOrderByPaymentDateDesc(Pageable pageable);

    // Get payments by orderCode with pagination, ordered by paymentDate DESC
    @Query("SELECT p FROM Payments p WHERE p.orderCode = :orderCode ORDER BY p.paymentDate DESC")
    Page<Payments> findByOrderCodeOrderByPaymentDateDesc(@Param("orderCode") Long orderCode, Pageable pageable);

    // ===========================
    // PAYMENT COUNTS BY TIME PERIOD
    // ===========================

    // Count payments by month (group by year-month and status)
    @Query(value = "SELECT DATE_FORMAT(p.PaymentDate, '%Y-%m') AS period, " +
            "COALESCE(p.Status, 'UNKNOWN') AS status, COUNT(p.PaymentID) AS count " +
            "FROM Payments p " +
            "WHERE p.PaymentDate IS NOT NULL " +
            "GROUP BY DATE_FORMAT(p.PaymentDate, '%Y-%m'), COALESCE(p.Status, 'UNKNOWN') " +
            "ORDER BY DATE_FORMAT(p.PaymentDate, '%Y-%m'), COALESCE(p.Status, 'UNKNOWN')", nativeQuery = true)
    List<Object[]> countPaymentsByMonthRaw();

    // Count payments by year (group by year and status)
    @Query(value = "SELECT YEAR(p.PaymentDate) AS period, " +
            "COALESCE(p.Status, 'UNKNOWN') AS status, COUNT(p.PaymentID) AS count " +
            "FROM Payments p " +
            "WHERE p.PaymentDate IS NOT NULL " +
            "GROUP BY YEAR(p.PaymentDate), COALESCE(p.Status, 'UNKNOWN') " +
            "ORDER BY YEAR(p.PaymentDate), COALESCE(p.Status, 'UNKNOWN')", nativeQuery = true)
    List<Object[]> countPaymentsByYearRaw();

    /**
     * Đếm số premium đăng ký trong tháng hiện tại (thay thế UserPremium.countPremiumThisMonth)
     * Đếm số Payments có status PAID/COMPLETED trong tháng hiện tại
     */
    @Query("SELECT COUNT(p) FROM Payments p " +
           "WHERE (p.status = 'PAID' OR p.status = 'COMPLETED') " +
           "AND MONTH(p.paymentDate) = MONTH(CURRENT_DATE) " +
           "AND YEAR(p.paymentDate) = YEAR(CURRENT_DATE)")
    int countPremiumThisMonth();
}