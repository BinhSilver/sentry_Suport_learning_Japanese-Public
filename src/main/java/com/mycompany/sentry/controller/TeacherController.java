package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.CourseForm;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.CourseRepository;
import com.mycompany.sentry.repository.LessonRepository;
import com.mycompany.sentry.repository.QuizRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/teacher")
public class TeacherController {

    @Autowired private CourseRepository courseRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private CourseService courseService;
    @Autowired private com.mycompany.sentry.service.LessonService lessonService;
    @Autowired private com.mycompany.sentry.service.CourseStatisticsService statisticsService;

    @GetMapping("/dashboard")
    public String dashboard(Model model,
                            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) return "redirect:/login";

        User teacher = userDetails.getUser();
        
        // Check if user has Teacher role (roleID = 3)
        if (teacher.getRoleID() == null || !teacher.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
            return "redirect:/profile?error=pending";
        }

        long totalCourses = courseRepository.countByCreatedBy(teacher);

        model.addAttribute("totalCourses", totalCourses);
        model.addAttribute("courses", courseRepository.findByCreatedBy(teacher));

        return "Teacher/dashboard";
    }

    // ==========================
    // EDIT COURSE
    // ==========================

    @GetMapping("/course/edit/{id}")
    public String editCourseForm(@PathVariable Integer id,
                                 Model model,
                                 @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) return "redirect:/login";

        Course course = courseService.findByIdWithCreatedBy(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
            throw new AccessDeniedException("Not authorized");

        CourseForm form = new CourseForm();
        form.setTitle(course.getTitle());
        form.setDescription(course.getDescription());
        form.setIsHidden(course.getIsHidden());
        form.setIsSuggested(course.getIsSuggested());
        form.setImageUrl(course.getImageUrl());

        model.addAttribute("courseForm", form);
        model.addAttribute("courseId", id);
        model.addAttribute("mode", "edit");
        model.addAttribute("formAction", "/teacher/course/edit/" + id);
        model.addAttribute("backUrl", "/teacher/dashboard");
        return "Course/form";
    }

    @PostMapping("/course/edit/{id}")
    public String updateCourse(@PathVariable Integer id,
                               @Valid @ModelAttribute("courseForm") CourseForm form,
                               BindingResult bindingResult,
                               @RequestParam(value = "imageFile", required = false) org.springframework.web.multipart.MultipartFile imageFile,
                               @RequestParam(value = "redirectToLessons", required = false) String redirectToLessons,
                               Model model,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               jakarta.servlet.http.HttpServletRequest request) {

        if (userDetails == null) return "redirect:/login";

        try {
            Course course = courseService.findByIdWithCreatedBy(id)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
                throw new AccessDeniedException("Not authorized");
            }

            if (bindingResult.hasErrors()) {
                model.addAttribute("mode", "edit");
                model.addAttribute("courseId", id);
                model.addAttribute("formAction", "/teacher/course/edit/" + id);
                model.addAttribute("backUrl", "/teacher/dashboard");
                return "Course/form";
            }

            courseService.update(id, form, imageFile);
            
            // Check if user wants to redirect to lessons page
            if ("true".equals(redirectToLessons)) {
                return "redirect:/courses/" + id + "/lessons/create?success=Course updated";
            }
            
            return "redirect:/teacher/dashboard?success=Course updated";
            
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("mode", "edit");
            model.addAttribute("courseId", id);
            model.addAttribute("formAction", "/teacher/course/edit/" + id);
            model.addAttribute("backUrl", "/teacher/dashboard");
            return "Course/form";
        }
    }

    // ==========================
    // DELETE COURSE
    // ==========================

    @PostMapping("/course/delete/{id}")
    public String deleteCourse(@PathVariable("id") Integer id,
                               @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        if (userDetails == null) {
            return "redirect:/login";
        }

        try {
            Course course = courseService.findByIdWithCreatedBy(id)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
                throw new AccessDeniedException("Not authorized");
            }

            courseService.delete(id);
            return "redirect:/teacher/dashboard?success=Course deleted successfully";

        } catch (Exception e) {
            return "redirect:/teacher/dashboard?error=Failed to delete course";
        }
    }

    // ==========================
    // DELETE LESSON
    // ==========================

    @PostMapping("/lesson/delete/{lessonId}")
    public String deleteLesson(@PathVariable Integer lessonId,
                               @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) return "redirect:/login";

        try {
            var lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            var course = lesson.getCourse();

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                throw new AccessDeniedException("Not authorized");

            lessonService.delete(lessonId);

            return "redirect:/courses/detail/" + course.getCourseID() + "?success=Lesson deleted successfully";

        } catch (Exception e) {
            e.printStackTrace();
            // Use simple error message to avoid URL encoding issues
            return "redirect:/teacher/dashboard?error=Failed to delete lesson";
        }
    }

    // ==========================
    // STATISTICS
    // ==========================

    @GetMapping("/statistics")
    public String statisticsPage(Model model,
                                  @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) return "redirect:/login";

        User teacher = userDetails.getUser();
        java.util.List<Course> courses = courseRepository.findByCreatedBy(teacher);
        
        // Add lesson count for each course
        java.util.Map<Integer, Long> lessonCounts = new java.util.HashMap<>();
        for (Course course : courses) {
            Long count = lessonRepository.countByCourseId(course.getCourseID());
            lessonCounts.put(course.getCourseID(), count);
        }
        
        model.addAttribute("courses", courses);
        model.addAttribute("lessonCounts", lessonCounts);

        return "Teacher/statistics";
    }

    @GetMapping("/course/{courseId}/stats")
    @ResponseBody
    public com.mycompany.sentry.dto.CourseStatisticsDTO getCourseStats(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            throw new AccessDeniedException("Not authenticated");
        }

        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
            throw new AccessDeniedException("Not authorized");
        }

        return statisticsService.getCourseStatistics(courseId);
    }
}