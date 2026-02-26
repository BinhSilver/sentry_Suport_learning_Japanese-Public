package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.CourseBrowseDTO;
import com.mycompany.sentry.service.CourseService;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class HomeController {

    @Autowired
    private CourseService courseService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping({"/", "/index"})
    @SuppressWarnings("null")
    public String index(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            HttpServletRequest request,
            Model model) {

        model.addAttribute("currentURI", request.getRequestURI());

        System.out.println("=== HOME CONTROLLER ===");
        System.out.println("Request URI: " + request.getRequestURI());
        System.out.println("UserDetails: " + (userDetails != null ? userDetails.getUsername() : "null"));
        System.out.println("Authentication: " + org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());

        // Get top 3 courses sorted by Bayesian Rating (for both logged in and guest users)
        List<CourseBrowseDTO> topCourses = courseService.findTop3ByBayesianRatingDTO();

        // Fallback to suggested courses if no courses found
        if (topCourses == null || topCourses.isEmpty()) {
            topCourses = courseService.findSuggestedTop3AsDTO();
        }

        // Final fallback to any visible courses
        if (topCourses == null || topCourses.isEmpty()) {
            topCourses = courseService.findTop3VisibleAsDTO();
        }

        // Tự động thêm thông tin user vào model nếu đã đăng nhập
        if (userDetails != null) {
            // Lấy user mới nhất từ database để có avatar updated
            Integer userId = userDetails.getUser().getUserID();
            User currentUser = userRepository.findById(userId)
                    .orElse(userDetails.getUser());

            model.addAttribute("loggedInUser", currentUser);
            model.addAttribute("currentUserId", userId);
            model.addAttribute("userRole", userDetails.getAuthorities());
        }

        model.addAttribute("courses", topCourses);
        model.addAttribute("showAllCourses", false);

        return "index"; // trỏ đến /templates/index.html
    }

    @GetMapping("/intro")
    @SuppressWarnings("null")
    public String intro(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            HttpServletRequest request,
            Model model) {

        model.addAttribute("currentURI", request.getRequestURI());

        // Tự động thêm thông tin user vào model nếu đã đăng nhập
        if (userDetails != null) {
            // Lấy user mới nhất từ database để có avatar updated
            Integer userId = userDetails.getUser().getUserID();
            User currentUser = userRepository.findById(userId)
                    .orElse(userDetails.getUser());

            model.addAttribute("loggedInUser", currentUser);
            model.addAttribute("currentUserId", userId);
            model.addAttribute("userRole", userDetails.getAuthorities());
        }

        return "Intro/intro"; // trỏ đến /templates/Intro/intro.html
    }
}
