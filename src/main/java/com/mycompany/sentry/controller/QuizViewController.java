package com.mycompany.sentry.controller;

import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Quiz;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.LessonRepository;
import com.mycompany.sentry.repository.QuizRepository;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.CourseService;
import com.mycompany.sentry.service.QuizAttemptService;
import com.mycompany.sentry.service.EnrollmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class QuizViewController {

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseService courseService;
    
    @Autowired
    private QuizAttemptService quizAttemptService;
    
    @Autowired
    private EnrollmentService enrollmentService;

    /**
     * GET /courses/{courseId}/lessons/{lessonId}/quiz/create
     * Trang tạo/chỉnh sửa quiz riêng cho 1 lesson
     */
    @GetMapping("/courses/{courseId}/lessons/{lessonId}/quiz/create")
    @Transactional(readOnly = true)
    public String createQuizForm(@PathVariable Integer courseId,
                                 @PathVariable Integer lessonId,
                                 Model model,
                                 @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

        if (lesson.getCourse() == null || !lesson.getCourse().getCourseID().equals(courseId)) {
            throw new IllegalArgumentException("Lesson does not belong to this course");
        }

        // Chỉ creator của course (teacher) mới được tạo/chỉnh sửa quiz
        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        if (course.getCreatedBy() == null ||
            !course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
            throw new AccessDeniedException("You do not have permission to manage quiz for this lesson");
        }

        model.addAttribute("lesson", lesson);
        model.addAttribute("course", course);

        return "Quiz/create";
    }

    @GetMapping("/quiz/{quizId}")
    @Transactional(readOnly = true)
    public String viewQuiz(@PathVariable Integer quizId, Model model,
                           @AuthenticationPrincipal CustomUserDetails userDetails) {
        // Load quiz với lesson và course để tránh lazy loading error
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found"));
        
        // Force load lesson và course để tránh lazy loading
        if (quiz.getLesson() == null) {
            throw new IllegalArgumentException("Quiz does not have a lesson");
        }
        
        Lesson lesson = quiz.getLesson();
        Course course = lesson.getCourse();
        
        if (course == null) {
            throw new IllegalArgumentException("Lesson does not have a course");
        }

        // Kiểm tra authentication
        if (userDetails == null) {
            return "redirect:/login?error=Please login to view this quiz";
        }
        
        User currentUser = userRepository.findById(userDetails.getUser().getUserID())
                .orElse(userDetails.getUser());
        
        // Kiểm tra quyền: owner hoặc enrolled user
        boolean isOwner = course.getCreatedBy() != null && 
                course.getCreatedBy().getUserID().equals(currentUser.getUserID());
        boolean isEnrolled = enrollmentService.isEnrolled(currentUser, course.getCourseID());
        
        if (!isOwner && !isEnrolled) {
            return "redirect:/courses/detail/" + course.getCourseID() + 
                   "?error=You must enroll in this course to view quizzes";
        }
        
        // Kiểm tra lock status (chỉ cho student, owner luôn được phép)
        if (!isOwner && isEnrolled) {
            boolean isLocked = quizAttemptService.isQuizLocked(currentUser.getUserID(), quizId);
            if (isLocked) {
                // Redirect về lesson detail với thông báo lock
                return "redirect:/lessons/" + lesson.getLessonID() + "/detail?error=" +
                       java.net.URLEncoder.encode(
                           "Quiz đã bị khóa. Bạn đã làm sai quiz quá 2 lần. Vui lòng xem lại video bài học để mở khóa quiz.",
                           java.nio.charset.StandardCharsets.UTF_8
                       );
            }
        }

        model.addAttribute("quiz", quiz);
        model.addAttribute("quizId", quizId);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentUserId", currentUser.getUserID());

        return "Quiz/view";
    }

    /**
     * GET /quiz/edit/{quizId}
     * Hiển thị form edit quiz
     * Redirect đến trang quiz riêng để edit quiz
     */
    @GetMapping("/quiz/edit/{quizId}")
    @Transactional(readOnly = true)
    public String editQuizForm(@PathVariable Integer quizId,
                               @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        // Load quiz với lesson và course
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found"));

        // Force load lesson và course để tránh lazy loading
        if (quiz.getLesson() == null) {
            throw new IllegalArgumentException("Quiz does not have a lesson");
        }
        
        Lesson lesson = quiz.getLesson();
        
        if (lesson.getCourse() == null) {
            throw new IllegalArgumentException("Lesson does not have a course");
        }
        
        Integer courseId = lesson.getCourse().getCourseID();
        
        // Load course với createdBy để kiểm tra quyền
        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        // Kiểm tra quyền: chỉ owner của course mới được edit
        if (course.getCreatedBy() == null || 
            !course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
            throw new AccessDeniedException("You do not have permission to edit this quiz");
        }

        // Redirect đến trang quiz riêng của lesson với quizId để edit
        return "redirect:/courses/" + courseId + "/lessons/" + lesson.getLessonID() + "/quiz/create?editQuizId=" + quizId;
    }

    /**
     * POST /quiz/delete/{quizId}
     * Xóa quiz (chỉ owner của course)
     *
     * Business rule mới:
     * - Teacher (owner course) không còn được phép xóa quiz nữa
     * - Quiz là bắt buộc và cố định cho mỗi lesson
     */
    @PostMapping("/quiz/delete/{quizId}")
    @Transactional
    public String deleteQuiz(@PathVariable Integer quizId,
                            @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        // Load quiz với lesson và course
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found"));

        // Force load lesson và course để tránh lazy loading
        if (quiz.getLesson() == null) {
            throw new IllegalArgumentException("Quiz does not have a lesson");
        }
        
        Lesson lesson = quiz.getLesson();
        Integer lessonId = lesson.getLessonID();
        
        if (lesson.getCourse() == null) {
            throw new IllegalArgumentException("Lesson does not have a course");
        }
        
        Integer courseId = lesson.getCourse().getCourseID();
        
        // Load course với createdBy để kiểm tra quyền
        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        // Kiểm tra quyền: chỉ owner của course mới được delete
        if (course.getCreatedBy() == null || 
            !course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
            throw new AccessDeniedException("You do not have permission to delete this quiz");
        }

        // Không cho phép xóa quiz nữa theo nghiệp vụ mới
        return "redirect:/courses/" + courseId + "/lessons/" + lessonId +
               "/detail?error=Quiz hiện tại là bắt buộc và không thể xóa. Bạn chỉ có thể chỉnh sửa quiz.";
    }
}

