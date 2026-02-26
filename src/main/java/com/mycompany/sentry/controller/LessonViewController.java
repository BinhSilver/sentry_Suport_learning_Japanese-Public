package com.mycompany.sentry.controller;

import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Alternative controller for lesson routes without courseId prefix
 * Handles /lessons/{lessonId}/... routes
 */
@Controller
@RequestMapping("/lessons")
public class LessonViewController {

    @Autowired private LessonService lessonService;
    @Autowired private CourseService courseService;
    @Autowired private GrammarService grammarService;
    @Autowired private KanjiService kanjiService;
    @Autowired private VocabularyService vocabularyService;
    @Autowired private QuizService quizService;
    @Autowired private ProgressService progressService;
    @Autowired private EnrollmentService enrollmentService;
    @Autowired private QuizResultService quizResultService;
    @Autowired private QuizAttemptService quizAttemptService;

    /* ===========================================================
       VIEW LESSON DETAIL
    ============================================================ */
    @GetMapping("/{lessonId}/detail")
    public String viewLessonDetail(
            @PathVariable Integer lessonId,
            Model model,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Lesson lesson = lessonService.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

        Course course = lesson.getCourse();
        
        // Check authentication
        if (userDetails == null) {
            return "redirect:/login?error=Please login to view this lesson";
        }
        
        User user = userDetails.getUser();
        
        // Check if user is owner
        boolean isOwner = course.getCreatedBy() != null &&
                course.getCreatedBy().getUserID().equals(user.getUserID());
        
        // Check if user is enrolled
        boolean isEnrolled = enrollmentService.isEnrolled(user, course.getCourseID());
        
        // Only allow owner or enrolled users to view lesson
        if (!isOwner && !isEnrolled) {
            return "redirect:/courses/detail/" + course.getCourseID() + 
                   "?error=You must enroll in this course to view lessons";
        }

        model.addAttribute("lesson", lesson);
        model.addAttribute("grammars", grammarService.findByLesson(lesson));
        model.addAttribute("kanjis", kanjiService.findByLesson(lesson));
        model.addAttribute("vocabularies", vocabularyService.findByLesson(lesson));
        model.addAttribute("quizzes", quizService.findByLesson(lesson));
        model.addAttribute("isOwner", isOwner);
        
        // Kiểm tra xem video đã được xem hết chưa (chỉ cho student, owner luôn được phép)
        boolean videoWatched = true; // Mặc định là true cho owner
        if (!isOwner && isEnrolled) {
            videoWatched = progressService.isVideoWatched(user, lesson);
        }
        model.addAttribute("videoWatched", videoWatched);
        model.addAttribute("hasVideo", lesson.getVideoUrl() != null && !lesson.getVideoUrl().isEmpty());
        
        // Kiểm tra lock status cho từng quiz (chỉ cho student, owner luôn được phép)
        java.util.Map<Integer, Boolean> quizLockStatus = new java.util.HashMap<>();
        if (!isOwner && isEnrolled) {
            java.util.List<com.mycompany.sentry.entity.Quiz> quizzes = quizService.findByLesson(lesson);
            for (com.mycompany.sentry.entity.Quiz quiz : quizzes) {
                boolean isLocked = quizAttemptService.isQuizLocked(user.getUserID(), quiz.getQuizID());
                quizLockStatus.put(quiz.getQuizID(), isLocked);
            }
        }
        model.addAttribute("quizLockStatus", quizLockStatus);
        
        // Get course progress info
        java.util.List<Lesson> allLessons = lessonService.findByCourse(course);
        ProgressService.CourseProgressInfo courseProgressInfo = 
            progressService.getCourseProgressInfo(user, course, allLessons);
        
        model.addAttribute("courseProgress", courseProgressInfo.progressPercent);
        model.addAttribute("completedLessons", courseProgressInfo.completedLessons);
        model.addAttribute("totalLessons", courseProgressInfo.totalLessons);
        
        // Check if current lesson is completed (video watched AND quiz passed >= 70%)
        boolean isLessonCompleted = false;
        if (!isOwner && isEnrolled) {
            isLessonCompleted = progressService.isLessonCompleted(user, lesson);
        } else if (isOwner) {
            // Owner luôn được coi là đã hoàn thành
            isLessonCompleted = true;
        }
        model.addAttribute("isLessonCompleted", isLessonCompleted);
        
        // Find next lesson in the course
        Lesson nextLesson = lessonService.findNextLesson(lesson);
        model.addAttribute("nextLesson", nextLesson);
        
        // Kiểm tra xem nextLesson có quiz hay không
        boolean nextLessonHasQuiz = false;
        if (nextLesson != null) {
            try {
                java.util.List<com.mycompany.sentry.entity.Quiz> nextLessonQuizzes = quizService.findByLesson(nextLesson);
                nextLessonHasQuiz = (nextLessonQuizzes != null && !nextLessonQuizzes.isEmpty());
                System.out.println("DEBUG: nextLesson ID = " + nextLesson.getLessonID() + ", hasQuiz = " + nextLessonHasQuiz + ", quizCount = " + (nextLessonQuizzes != null ? nextLessonQuizzes.size() : 0));
            } catch (Exception e) {
                // Nếu có lỗi khi kiểm tra quiz, mặc định là false
                System.err.println("ERROR checking quiz for nextLesson: " + e.getMessage());
                e.printStackTrace();
                nextLessonHasQuiz = false;
            }
        }
        model.addAttribute("nextLessonHasQuiz", nextLessonHasQuiz);
        
        // Kiểm tra xem có thể truy cập lesson này không (chỉ áp dụng cho student, không áp dụng cho owner)
        boolean canAccessLesson = true;
        String accessDeniedMessage = null;
        
        if (!isOwner && isEnrolled) {
            // Tìm lesson trước đó
            Lesson previousLesson = lessonService.findPreviousLesson(lesson);
            
            if (previousLesson != null) {
                // Kiểm tra xem đã pass quiz của lesson trước chưa
                boolean previousLessonQuizPassed = quizResultService.checkLessonQuizPassed(
                    user.getUserID(), 
                    previousLesson.getLessonID()
                );
                
                if (!previousLessonQuizPassed) {
                    canAccessLesson = false;
                    accessDeniedMessage = "Bạn cần hoàn thành và đạt ít nhất 70% trong quiz của bài học trước (" + previousLesson.getTitle() + ") để tiếp tục học bài này.";
                }
            }
            // Nếu là lesson đầu tiên (previousLesson == null), luôn cho phép truy cập
        }
        
        // Nếu không thể truy cập, redirect về course detail với thông báo lỗi
        if (!canAccessLesson) {
            return "redirect:/courses/detail/" + course.getCourseID() + "?error=" + 
                   java.net.URLEncoder.encode(accessDeniedMessage, java.nio.charset.StandardCharsets.UTF_8);
        }
        
        model.addAttribute("canAccessLesson", canAccessLesson);
        model.addAttribute("accessDeniedMessage", accessDeniedMessage);

        return "Lesson/detail";
    }

    /* ===========================================================
       DELETE LESSON
    ============================================================ */
    @PostMapping("/{lessonId}/delete")
    public String deleteLesson(
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null)
            return "redirect:/login";

        try {
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            Integer courseId = lesson.getCourse().getCourseID();

            Course course = courseService.findByIdWithCreatedBy(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                throw new AccessDeniedException("Not authorized");

            lessonService.delete(lessonId);

            return "redirect:/courses/detail/" + courseId + "?success=Lesson deleted successfully";

        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/lessons/" + lessonId + "/detail?error=" + e.getMessage();
        }
    }
}
