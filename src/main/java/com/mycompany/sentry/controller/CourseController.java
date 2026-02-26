package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.CourseBrowseDTO;
import com.mycompany.sentry.dto.CourseForm;
import com.mycompany.sentry.dto.CourseSearchDTO;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.CourseService;
import com.mycompany.sentry.service.EnrollmentService;
import com.mycompany.sentry.service.ProgressService;
import com.mycompany.sentry.service.LessonService;
import com.mycompany.sentry.service.QuizResultService;
import com.mycompany.sentry.repository.LessonRepository;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.Locale;

import java.util.List;

@Controller
@RequestMapping("/courses")
public class CourseController {

    @Autowired
    private CourseService courseService;

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private LessonRepository lessonRepository;
    
    @Autowired
    private LessonService lessonService;

    @Autowired
    private MessageSource messageSource;
    
    @Autowired
    private ProgressService progressService;
    
    @Autowired
    private QuizResultService quizResultService;

    // ==========================
    // STUDENT VIEW
    // ==========================

    @GetMapping
    public String list(Model model) {
        model.addAttribute("courses", courseService.findAll());
        return "Course/browse";
    }

    @GetMapping("/browse")
    public String browse(Model model,
                        @RequestParam(defaultValue = "newest") String sort,
                        @RequestParam(defaultValue = "false") boolean asc) {

        List<CourseBrowseDTO> courses = courseService.findCoursesForBrowse(sort, asc);
        model.addAttribute("courses", courses);
        model.addAttribute("currentSort", sort);
        model.addAttribute("currentAsc", asc);

        return "Course/browse";
    }

    // Temporary endpoint to populate test data
    @GetMapping("/populate-test-data")
    public String populateTestData() {
        try {
            courseService.populateTestData();
            return "redirect:/courses/browse";
        } catch (Exception e) {
            System.err.println("Error populating test data: " + e.getMessage());
            return "redirect:/courses/browse";
        }
    }

    @GetMapping("/view/{id}")
    public String view(@PathVariable Integer id, Model model) {
        Course c = courseService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        model.addAttribute("course", c);
        return "Course/view";
    }

    @GetMapping("/detail/{id}")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String detail(@PathVariable Integer id,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "9") int size,
                         Model model,
                         @AuthenticationPrincipal CustomUserDetails userDetails) {

        Course c = courseService.findByIdWithCreatedBy(id)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        model.addAttribute("course", c);

        boolean isEnrolled = false;
        boolean isOwner = false;

        if (userDetails != null) {
            User user = userDetails.getUser();
            model.addAttribute("loggedInUser", user);

            isOwner = c.getCreatedBy() != null &&
                    c.getCreatedBy().getUserID().equals(user.getUserID());

            isEnrolled = enrollmentService.isEnrolled(user, id);
        }

        // Always set these attributes, even if false
        model.addAttribute("isOwner", isOwner);
        model.addAttribute("isEnrolled", isEnrolled);

        if (isEnrolled || isOwner) {
            // Use pagination for lessons
            Pageable pageable = PageRequest.of(page, size);
            Page<Lesson> lessonPage = lessonService.findByCourse(c, pageable);
            
            model.addAttribute("lessons", lessonPage.getContent());
            model.addAttribute("currentPage", lessonPage.getNumber());
            model.addAttribute("totalPages", lessonPage.getTotalPages());
            model.addAttribute("totalLessons", lessonPage.getTotalElements());
            model.addAttribute("pageSize", size);

            // Flag: course có lesson nào chưa có quiz không (chỉ cần khi owner/teacher)
            boolean hasLessonWithoutQuiz = lessonService.hasLessonsWithoutQuiz(c);
            model.addAttribute("hasLessonWithoutQuiz", hasLessonWithoutQuiz);
            
            // Calculate course progress for enrolled students
            // Need to get all lessons for progress calculation
            if (isEnrolled && !isOwner && userDetails != null) {
                User user = userDetails.getUser();
                List<Lesson> allLessons = lessonRepository.findByCourse(c);
                ProgressService.CourseProgressInfo courseProgressInfo = 
                    progressService.getCourseProgressInfo(user, c, allLessons);
                
                model.addAttribute("courseProgress", courseProgressInfo.progressPercent);
                model.addAttribute("completedLessons", courseProgressInfo.completedLessons);
                model.addAttribute("totalLessonsCount", courseProgressInfo.totalLessons);
                
                // Tạo Map để lưu trạng thái unlock của từng lesson (chỉ cho student)
                java.util.Map<Integer, Boolean> lessonUnlockStatus = new java.util.HashMap<>();
                for (int i = 0; i < allLessons.size(); i++) {
                    Lesson lesson = allLessons.get(i);
                    boolean isUnlocked = false;
                    
                    if (i == 0) {
                        // Lesson đầu tiên luôn được unlock
                        isUnlocked = true;
                    } else {
                        // Kiểm tra xem đã pass quiz của lesson trước chưa
                        Lesson previousLesson = allLessons.get(i - 1);
                        isUnlocked = quizResultService.checkLessonQuizPassed(
                            user.getUserID(), 
                            previousLesson.getLessonID()
                        );
                    }
                    
                    lessonUnlockStatus.put(lesson.getLessonID(), isUnlocked);
                }
                
                model.addAttribute("lessonUnlockStatus", lessonUnlockStatus);
            }
        }

        return "Course/detail";
    }

    // ==========================
    // STUDENT ENROLL
    // ==========================

    @PostMapping("/enroll/{id}")
    public String enroll(@PathVariable Integer id,
                         @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null)
            return "redirect:/login";

        enrollmentService.enroll(userDetails.getUser(), id);

        return "redirect:/courses/detail/" + id + "?enrolled=true";
    }

    // ==========================
    // START LEARNING - Redirect to first lesson
    // ==========================
    
    @GetMapping("/{courseId}/lessons")
    public String startLearning(@PathVariable Integer courseId,
                                @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        if (userDetails == null) {
            return "redirect:/login";
        }

        // Check if user is enrolled or is owner
        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        
        User user = userDetails.getUser();
        boolean isOwner = course.getCreatedBy() != null &&
                course.getCreatedBy().getUserID().equals(user.getUserID());
        boolean isEnrolled = enrollmentService.isEnrolled(user, courseId);
        
        if (!isOwner && !isEnrolled) {
            return "redirect:/courses/detail/" + courseId + "?error=Please enroll first";
        }

        // Get first lesson
        List<Lesson> lessons = lessonRepository.findByCourse(course);
        
        if (lessons.isEmpty()) {
            return "redirect:/courses/detail/" + courseId + "?error=No lessons available yet";
        }
        
        // Redirect to first lesson
        Lesson firstLesson = lessons.get(0);
        return "redirect:/lessons/" + firstLesson.getLessonID() + "/detail";
    }

    // ==========================
    // TEACHER CREATE COURSE (redirect to lesson builder)
    // ==========================

    @GetMapping("/add")
    public String addForm(Model model,
                          @AuthenticationPrincipal CustomUserDetails userDetails,
                          Locale locale) {

        if (userDetails == null) return "redirect:/login";

        model.addAttribute("courseForm", new CourseForm());
        model.addAttribute("mode", "add");
        model.addAttribute("formAction", "/courses/add");

        // Add i18n messages to model
        model.addAttribute("pageTitle", messageSource.getMessage("course.form.create.title", null, locale));
        model.addAttribute("pageHeader", messageSource.getMessage("course.form.create.header", null, locale));
        model.addAttribute("submitButtonText", messageSource.getMessage("course.form.create.button", null, locale));
        model.addAttribute("cancelButtonText", messageSource.getMessage("course.form.cancel.button", null, locale));

        return "Course/form";
    }

    @PostMapping("/add")
    public String create(@Valid @ModelAttribute("courseForm") CourseForm form,
                         BindingResult bindingResult,
                         @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                         Model model,
                         @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("mode", "add");
            model.addAttribute("formAction", "/courses/add");
            return "Course/form";
        }

        try {
            Course createdCourse = courseService.create(form, imageFile, userDetails.getUser());
            return "redirect:/courses/" + createdCourse.getCourseID() + "/lessons/create";

        } catch (Exception e) {
            model.addAttribute("error", "Error creating course: " + e.getMessage());
            model.addAttribute("mode", "add");
            model.addAttribute("formAction", "/courses/add");
            return "Course/form";
        }
    }

    // ==========================
    // AJAX SEARCH
    // ==========================

    @GetMapping("/searchCourse")
    public ResponseEntity<List<CourseSearchDTO>> searchCourses(
            @RequestParam("query") String query) {

        return ResponseEntity.ok(courseService.searchVisibleCourses(query));
    }
}