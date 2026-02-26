package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.PaymentCountsDTO;
import com.mycompany.sentry.dto.PaymentListItemDTO;
import com.mycompany.sentry.dto.SummaryStatsDTO;
import com.mycompany.sentry.dto.TimeSeriesDTO;
import com.mycompany.sentry.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Secured("ROLE_ADMIN")
public class AdminApiController {

    private final AdminService adminService;

    // Summary stats
    @GetMapping("/summary-stats")
    public ResponseEntity<SummaryStatsDTO> getSummaryStats() {
        return ResponseEntity.ok(adminService.getSummaryStats());
    }

    // User registrations
    @GetMapping("/user-registrations")
    public ResponseEntity<List<TimeSeriesDTO>> getUserRegistrations(
            @RequestParam(defaultValue = "month") String period) {
        return ResponseEntity.ok(adminService.getUserRegistrations(period));
    }

    // Revenue growth
    @GetMapping("/revenue-growth")
    public ResponseEntity<List<TimeSeriesDTO>> getRevenueGrowth(
            @RequestParam(defaultValue = "month") String period) {
        return ResponseEntity.ok(adminService.getRevenueGrowth(period));
    }

    // Get payments list with pagination and optional orderCode filter
    @GetMapping("/payments")
    public ResponseEntity<Page<PaymentListItemDTO>> getPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) Long orderCode) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(adminService.getPayments(pageable, orderCode));
    }

    // Payment counts by time period
    @GetMapping("/payment-counts")
    public ResponseEntity<List<PaymentCountsDTO>> getPaymentCounts(
            @RequestParam(defaultValue = "month") String period) {
        return ResponseEntity.ok(adminService.getPaymentCounts(period));
    }
}