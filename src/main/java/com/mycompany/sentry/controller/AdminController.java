package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.CourseManagementDTO;
import com.mycompany.sentry.dto.TeacherApplicationDTO;
import com.mycompany.sentry.dto.UserManagementDTO;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.CourseService;
import com.mycompany.sentry.service.FeedbackService;
import com.mycompany.sentry.service.TeacherService;
import com.mycompany.sentry.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Controller
@RequestMapping("/Admin")
public class AdminController {
    
    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    private final UserService userService;
    private final CourseService courseService;
    private final FeedbackService feedbackService;
    private final TeacherService teacherService;

    public AdminController(UserService userService, CourseService courseService, FeedbackService feedbackService, TeacherService teacherService) {
        this.userService = userService;
        this.courseService = courseService;
        this.feedbackService = feedbackService;
        this.teacherService = teacherService;
    }

    @GetMapping("/admindashboard")
    public String showAdminDashboard() {
        return "Admin/admindashboard";
    }

    @GetMapping("/userManagement")
    public String showUserManagement(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "All Roles") String role,
            @RequestParam(defaultValue = "All Status") String status,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        int pageSize = 10; // Số user mỗi trang
        Pageable pageable = PageRequest.of(page, pageSize);
        Page<UserManagementDTO> userPage = userService.findUsersWithFilters(search, role, status, pageable);

        model.addAttribute("users", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("searchTerm", search);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("hasUsers", !userPage.isEmpty());

        return "Admin/user-manager";
    }

    @PostMapping("/userManagement")
    public String handleUserAction(
            @RequestParam Integer userId,
            @RequestParam String action,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "All Roles") String role,
            @RequestParam(defaultValue = "All Status") String status,
            @RequestParam(defaultValue = "0") int page,
            RedirectAttributes redirectAttributes) {

        boolean success = false;
        String message = "";

        switch (action) {
            case "active":
                success = userService.activateUser(userId);
                message = success ? "usermgmt.success.activate" : "usermgmt.error.action";
                break;
            case "block":
                success = userService.blockUser(userId);
                message = success ? "usermgmt.success.deactivate" : "usermgmt.error.action";
                break;
        }

        if (success) {
            redirectAttributes.addFlashAttribute("message", message);
        } else {
            redirectAttributes.addFlashAttribute("error", "usermgmt.error.action");
        }

        // Preserve current filter and pagination state
        String redirectUrl = "/Admin/userManagement?page=" + page + "&role=" + role + "&status=" + status + "&search=" + search;
        return "redirect:" + redirectUrl;
    }

    @PostMapping("/userManagement/ajax")
    public ResponseEntity<?> handleUserActionAjax(
            @RequestParam Integer userId,
            @RequestParam String action) {

        try {
            boolean success = false;
            String message = "";

            switch (action) {
                case "active":
                    success = userService.activateUser(userId);
                    message = success ? "usermgmt.success.activate" : "usermgmt.error.action";
                    break;
                case "block":
                    success = userService.blockUser(userId);
                    message = success ? "usermgmt.success.deactivate" : "usermgmt.error.action";
                    break;
                default:
                    return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Invalid action"));
            }

            if (success) {
                return ResponseEntity.ok(Map.of("success", true, "message", message));
            } else {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", message));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "usermgmt.error.action"));
        }
    }

    @GetMapping("/userDetail")
    public String showUserDetail(@RequestParam Integer userId, Model model) {
        // Optional: Implement user detail view
        // For now, redirect back to user management
        return "redirect:/Admin/userManagement";
    }

    @GetMapping("/userStatistics")
    public String showUserStatistics() {
        return "Admin/admin-statistics";
    }

    @GetMapping("/courseManagement")
    public String showCourseManagement(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "All Visibility") String visibility,
            @RequestParam(defaultValue = "All Suggestions") String suggestion,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        int pageSize = 10; // Số course mỗi trang
        Pageable pageable = PageRequest.of(page, pageSize);
        Page<CourseManagementDTO> coursePage = courseService.findCoursesWithFilters(search, visibility, suggestion, pageable);

        model.addAttribute("courses", coursePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", coursePage.getTotalPages());
        model.addAttribute("searchTerm", search);
        model.addAttribute("selectedVisibility", visibility);
        model.addAttribute("selectedSuggestion", suggestion);
        model.addAttribute("hasCourses", !coursePage.isEmpty());

        return "Admin/course-manager";
    }

    @PostMapping("/courseManagement")
    public String handleCourseAction(
            @RequestParam Integer courseId,
            @RequestParam String action,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "All Visibility") String visibility,
            @RequestParam(defaultValue = "All Suggestions") String suggestion,
            @RequestParam(defaultValue = "0") int page,
            RedirectAttributes redirectAttributes) {

        boolean success = false;
        String message = "";

        switch (action) {
            case "toggle_visibility":
                success = courseService.toggleCourseVisibility(courseId);
                message = success ? "coursemgmt.success.toggle.visibility" : "coursemgmt.error.action";
                break;
            case "toggle_suggestion":
                success = courseService.toggleCourseSuggestion(courseId);
                message = success ? "coursemgmt.success.toggle.suggestion" : "coursemgmt.error.action";
                break;
            case "hide":
                success = courseService.hideCourse(courseId);
                message = success ? "coursemgmt.success.hide" : "coursemgmt.error.action";
                break;
            case "show":
                success = courseService.showCourse(courseId);
                message = success ? "coursemgmt.success.show" : "coursemgmt.error.action";
                break;
            case "suggest":
                success = courseService.suggestCourse(courseId);
                message = success ? "coursemgmt.success.suggest" : "coursemgmt.error.action";
                break;
            case "unsuggest":
                success = courseService.unsuggestCourse(courseId);
                message = success ? "coursemgmt.success.unsuggest" : "coursemgmt.error.action";
                break;
        }

        if (success) {
            redirectAttributes.addFlashAttribute("message", message);
        } else {
            redirectAttributes.addFlashAttribute("error", "coursemgmt.error.action");
        }

        // Preserve current filter and pagination state
        String redirectUrl = "/Admin/courseManagement?page=" + page + "&visibility=" + visibility + "&suggestion=" + suggestion + "&search=" + search;
        return "redirect:" + redirectUrl;
    }

    @GetMapping("/courseDetail")
    public String showCourseDetail(@RequestParam Integer courseId, Model model) {
        // Optional: Implement course detail view
        // For now, redirect back to course management
        return "redirect:/Admin/courseManagement";
    }

    // ==================== FEEDBACK MANAGEMENT ====================

    @GetMapping("/feedbackManagement")
    public String showFeedbackManagement(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer courseId,
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasReports,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Model model) {

        try {
            // Get feedback list with filters
            var feedbackResult = feedbackService.getAllFeedbackAdmin(page, size, courseId, userId, rating, hasReports, search, sortBy, sortDir);
            model.addAttribute("feedbacks", feedbackResult.getFeedbacks());
            model.addAttribute("currentPage", feedbackResult.getCurrentPage());
            model.addAttribute("totalPages", feedbackResult.getTotalPages());
            model.addAttribute("totalElements", feedbackResult.getTotalElements());
            model.addAttribute("hasNext", feedbackResult.isHasNext());
            model.addAttribute("hasPrevious", feedbackResult.isHasPrevious());

            // Get feedback statistics
            var stats = feedbackService.getFeedbackStatistics();
            model.addAttribute("feedbackStats", stats);

            // Preserve filter parameters
            model.addAttribute("courseId", courseId);
            model.addAttribute("userId", userId);
            model.addAttribute("rating", rating);
            model.addAttribute("hasReports", hasReports);
            model.addAttribute("search", search);
            model.addAttribute("sortBy", sortBy);
            model.addAttribute("sortDir", sortDir);
            model.addAttribute("pageSize", size);

        } catch (Exception e) {
            model.addAttribute("error", "Failed to load feedback data: " + e.getMessage());
        }

        return "Admin/feedbackManagement";
    }

    @PostMapping("/deleteFeedback")
    public String deleteFeedbackAdmin(
            @RequestParam Integer feedbackId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer courseId,
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasReports,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            RedirectAttributes redirectAttributes) {

        try {
            // Note: Admin can delete any feedback, so we need to create a dummy admin user or modify service
            // For now, we'll call service without user validation since this is admin action
            feedbackService.deleteFeedbackAdmin(feedbackId);
            redirectAttributes.addFlashAttribute("success", "Feedback deleted successfully");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to delete feedback: " + e.getMessage());
        }

        // Preserve current filter and pagination state
        String redirectUrl = "/Admin/feedbackManagement?page=" + page + "&size=" + size;
        if (courseId != null) redirectUrl += "&courseId=" + courseId;
        if (userId != null) redirectUrl += "&userId=" + userId;
        if (rating != null) redirectUrl += "&rating=" + rating;
        if (hasReports != null) redirectUrl += "&hasReports=" + hasReports;
        if (search != null && !search.trim().isEmpty()) redirectUrl += "&search=" + search;
        redirectUrl += "&sortBy=" + sortBy + "&sortDir=" + sortDir;

        return "redirect:" + redirectUrl;
    }

    // ==================== AJAX ENDPOINTS ====================

    @PostMapping("/deleteFeedback/ajax")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteFeedbackAjax(
            @RequestParam Integer feedbackId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer courseId,
            @RequestParam(required = false) Integer userId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean hasReports,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Map<String, Object> response = new HashMap<>();

        try {
            feedbackService.deleteFeedbackAdmin(feedbackId);
            response.put("success", true);
            response.put("message", "Feedback deleted successfully");
        } catch (Exception e) {
            logger.error("Failed to delete feedback via AJAX", e);
            response.put("success", false);
            response.put("message", "Failed to delete feedback: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        return ResponseEntity.ok(response);
    }

    // ==================== TEACHER APPLICATION MANAGEMENT ====================
    
    @GetMapping("/teacherApplications")
    public String showTeacherApplications(Model model) {
        try {
            logger.debug("Loading teacher applications page...");
            List<TeacherApplicationDTO> applications = teacherService.getPendingApplications();
            if (applications == null) {
                logger.warn("getPendingApplications returned null, using empty list");
                applications = List.of();
            }
            logger.debug("Loaded {} applications", applications.size());
            model.addAttribute("applications", applications);
            model.addAttribute("hasApplications", !applications.isEmpty());
            logger.debug("Successfully prepared model for teacher applications page");
        } catch (Exception e) {
            logger.error("Error loading teacher applications", e);
            e.printStackTrace(); // Print stack trace for debugging
            model.addAttribute("error", "Failed to load teacher applications: " + e.getMessage());
            model.addAttribute("applications", List.of());
            model.addAttribute("hasApplications", false);
        }
        return "Admin/teacher-applications";
    }
    
    @PostMapping("/teacherApplications/approve")
    public ResponseEntity<?> approveApplication(
            @RequestParam Integer applicationId,
            @AuthenticationPrincipal CustomUserDetails adminDetails,
            RedirectAttributes redirectAttributes) {
        try {
            if (adminDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("success", false, "message", "Unauthorized"));
            }
            
            Integer adminUserId = adminDetails.getUser().getUserID();
            teacherService.approveApplication(applicationId, adminUserId);
            
            redirectAttributes.addFlashAttribute("success", "Application approved successfully");
            return ResponseEntity.ok(Map.of("success", true, "message", "Application approved successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to approve application: " + e.getMessage()));
        }
    }
    
    @PostMapping("/teacherApplications/reject")
    public ResponseEntity<?> rejectApplication(
            @RequestParam Integer applicationId,
            @RequestParam String rejectionReason,
            @AuthenticationPrincipal CustomUserDetails adminDetails,
            RedirectAttributes redirectAttributes) {
        try {
            if (adminDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("success", false, "message", "Unauthorized"));
            }
            
            if (rejectionReason == null || rejectionReason.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Rejection reason is required"));
            }
            
            Integer adminUserId = adminDetails.getUser().getUserID();
            teacherService.rejectApplication(applicationId, rejectionReason.trim(), adminUserId);
            
            redirectAttributes.addFlashAttribute("success", "Application rejected successfully");
            return ResponseEntity.ok(Map.of("success", true, "message", "Application rejected successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to reject application: " + e.getMessage()));
        }
    }
    
    @GetMapping("/teacherApplications/history/{userId}")
    public ResponseEntity<?> getApplicationHistory(
            @PathVariable Integer userId,
            @AuthenticationPrincipal CustomUserDetails adminDetails) {
        try {
            if (adminDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("success", false, "message", "Unauthorized"));
            }
            
            List<com.mycompany.sentry.dto.TeacherApplicationHistoryDTO> history = 
                    teacherService.getApplicationHistory(userId);
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", history
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to load history: " + e.getMessage()));
        }
    }
}