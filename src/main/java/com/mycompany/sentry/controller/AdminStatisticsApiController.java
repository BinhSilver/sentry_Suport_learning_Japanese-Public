package com.mycompany.sentry.controller;

import com.mycompany.sentry.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin-api")
public class AdminStatisticsApiController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/userstats")
    public ResponseEntity<List<Map<String, Object>>> getUserStats(@RequestParam String period) {
        try {
            List<Map<String, Object>> stats;

            if ("year".equals(period)) {
                // Group by year
                stats = userRepository.findAll().stream()
                    .filter(user -> user.getCreatedAt() != null)
                    .collect(Collectors.groupingBy(
                        user -> user.getCreatedAt().getYear(),
                        Collectors.counting()
                    ))
                    .entrySet().stream()
                    .map(entry -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("period", String.valueOf(entry.getKey()));
                        map.put("count", entry.getValue().intValue());
                        return map;
                    })
                    .sorted((a, b) -> ((String) b.get("period")).compareTo((String) a.get("period")))
                    .collect(Collectors.toList());
            } else {
                // Group by month (default)
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yyyy");
                stats = userRepository.findAll().stream()
                    .filter(user -> user.getCreatedAt() != null)
                    .collect(Collectors.groupingBy(
                        user -> user.getCreatedAt().format(formatter),
                        Collectors.counting()
                    ))
                    .entrySet().stream()
                    .map(entry -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("period", entry.getKey());
                        map.put("count", entry.getValue().intValue());
                        return map;
                    })
                    .sorted((a, b) -> ((String) b.get("period")).compareTo((String) a.get("period")))
                    .collect(Collectors.toList());
            }

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/userrolestats")
    public ResponseEntity<List<Map<String, Object>>> getUserRoleStats() {
        try {
            // Get total users count
            long totalUsers = userRepository.count();

            // Group by role
            Map<Integer, Long> roleCounts = userRepository.findAll().stream()
                .collect(Collectors.groupingBy(
                    user -> user.getRoleID() != null ? user.getRoleID() : 1, // Default to 1 if null
                    Collectors.counting()
                ));

            // Convert to response format with percentages
            List<Map<String, Object>> stats = roleCounts.entrySet().stream()
                .map(entry -> {
                    int roleId = entry.getKey();
                    long count = entry.getValue();
                    double percentage = totalUsers > 0 ? (count * 100.0) / totalUsers : 0.0;

                    String roleName = switch (roleId) {
                        case 1 -> "Miễn phí";
                        case 2 -> "Premium";
                        case 3 -> "Giáo viên";
                        case 4 -> "Quản trị viên";
                        default -> "Không xác định";
                    };

                    Map<String, Object> map = new HashMap<>();
                    map.put("role", roleName);
                    map.put("count", (int) count);
                    map.put("percent", String.format("%.1f", percentage));
                    return map;
                })
                .collect(Collectors.toList());

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
