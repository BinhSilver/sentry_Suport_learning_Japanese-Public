package com.mycompany.sentry.controller;

import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Progress;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.LessonService;
import com.mycompany.sentry.service.ProgressService;
import com.mycompany.sentry.service.QuizAttemptService;
import com.mycompany.sentry.service.QuizService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    @Autowired
    private ProgressService progressService;

    @Autowired
    private LessonService lessonService;
    
    @Autowired
    private QuizAttemptService quizAttemptService;
    
    @Autowired
    private QuizService quizService;

    /**
     * Update progress for a lesson
     */
    @PostMapping("/update")
    public ResponseEntity<?> updateProgress(
            @RequestParam Integer lessonId,
            @RequestParam Integer completionPercent,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            Progress progress = progressService.updateProgress(
                    userDetails.getUser(), 
                    lesson, 
                    completionPercent
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("progress", progress.getCompletionPercent());
            response.put("message", "Progress updated successfully");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Mark lesson as completed (100%)
     * Chỉ đánh dấu khi cả video đã xem và quiz đã pass >= 70%
     */
    @PostMapping("/complete/{lessonId}")
    public ResponseEntity<?> markAsCompleted(
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            // Kiểm tra điều kiện trước khi đánh dấu hoàn thành
            boolean videoWatched = progressService.isVideoWatched(userDetails.getUser(), lesson);
            boolean quizPassed = progressService.isQuizPassed(userDetails.getUser(), lesson);
            
            if (!videoWatched || !quizPassed) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", false);
                response.put("error", "Lesson cannot be completed");
                response.put("videoWatched", videoWatched);
                response.put("quizPassed", quizPassed);
                response.put("message", "You must watch the video and pass the quiz (>= 70%) to complete the lesson");
                return ResponseEntity.badRequest().body(response);
            }

            Progress progress = progressService.markLessonAsCompleted(
                    userDetails.getUser(), 
                    lesson
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("progress", progress.getCompletionPercent());
            response.put("message", "Lesson marked as completed");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get progress for a lesson
     */
    @GetMapping("/lesson/{lessonId}")
    public ResponseEntity<?> getProgress(
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            Integer progress = progressService.getProgressForLesson(
                    userDetails.getUser(), 
                    lesson
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("progress", progress);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Mark video as watched
     * Nếu quiz đã pass >= 70%, tự động đánh dấu lesson hoàn thành
     */
    @PostMapping("/video-watched/{lessonId}")
    public ResponseEntity<?> markVideoAsWatched(
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of("error", "User not authenticated"));
        }

        try {
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

            // Đánh dấu video đã xem và kiểm tra xem có thể hoàn thành lesson không
            Progress progress = progressService.markVideoAsWatched(
                    userDetails.getUser(), 
                    lesson
            );
            
            // Reset quiz attempts khi user xem lại video (unlock quiz)
            java.util.List<com.mycompany.sentry.entity.Quiz> quizzes = quizService.findByLesson(lesson);
            for (com.mycompany.sentry.entity.Quiz quiz : quizzes) {
                quizAttemptService.resetAttempts(
                    userDetails.getUser().getUserID(), 
                    quiz.getQuizID()
                );
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("videoWatched", true);
            response.put("progress", progress.getCompletionPercent());
            
            // Kiểm tra xem lesson đã hoàn thành chưa
            boolean isCompleted = progressService.isLessonCompleted(userDetails.getUser(), lesson);
            response.put("lessonCompleted", isCompleted);
            
            if (isCompleted) {
                response.put("message", "Video watched and quiz passed! Lesson completed!");
            } else {
                response.put("message", "Video marked as watched. Quiz unlocked. Complete the quiz to finish the lesson.");
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

