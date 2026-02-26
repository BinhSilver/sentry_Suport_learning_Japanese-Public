package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.LessonDetailForm;
import com.mycompany.sentry.entity.*;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.*;
import com.mycompany.sentry.util.PremiumCheckUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.*;

@Controller
@RequestMapping("/courses/{courseId}/lessons")
public class LessonController {

    @Autowired private LessonService lessonService;
    @Autowired private CourseService courseService;
    @Autowired private GrammarService grammarService;
    @Autowired private KanjiService kanjiService;
    @Autowired private VocabularyService vocabularyService;
    @Autowired private QuizService quizService;
    @Autowired private EnrollmentService enrollmentService;
    @Autowired private ProgressService progressService;
    @Autowired private QuizResultService quizResultService;

    /* ===========================================================
       LOAD MANAGE PAGE
    ============================================================ */
    @GetMapping("/create")
    public String createForm(@PathVariable Integer courseId,
                             Model model,
                             @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) return "redirect:/login";

        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID())) {
            throw new AccessDeniedException("Not authorized");
        }

        model.addAttribute("course", course);
        model.addAttribute("courseId", courseId);
        // Flag để UI biết có lesson nào chưa có quiz hay không
        model.addAttribute("hasLessonWithoutQuiz", lessonService.hasLessonsWithoutQuiz(course));
        
        // Kiểm tra premium status cho teacher
        User currentUser = userDetails.getUser();
        model.addAttribute("isPremium", PremiumCheckUtil.isPremiumValid(currentUser));
        model.addAttribute("showUpgrade", PremiumCheckUtil.needsUpgrade(currentUser));

        return "Course/manage-lessons";
    }


    /* ===========================================================
       CREATE LESSON (AJAX)
    ============================================================ */
    @PostMapping("/create-ajax")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createAjax(
            @PathVariable Integer courseId,
            @ModelAttribute LessonDetailForm form,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile) {

        try {
            System.out.println("=== createAjax called ===");
            System.out.println("Course ID: " + courseId);
            System.out.println("Form title: " + form.getTitle());
            System.out.println("Form description: " + form.getDescription());
            System.out.println("Form videoUrl: " + form.getVideoUrl());
            System.out.println("Form grammars size: " + (form.getGrammars() != null ? form.getGrammars().size() : "null"));
            System.out.println("Form kanjis size: " + (form.getKanjis() != null ? form.getKanjis().size() : "null"));
            System.out.println("Form vocabularies size: " + (form.getVocabularies() != null ? form.getVocabularies().size() : "null"));
            
            // Validate required fields
            if (form.getTitle() == null || form.getTitle().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Title is required"
                ));
            }
            
            Lesson lesson = lessonService.createWithDetails(form, courseId, videoFile);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "lessonId", lesson.getLessonID(),
                    "title", lesson.getTitle()
            ));

        } catch (Exception e) {
            System.err.println("❌ Error in createAjax:");
            System.err.println("Error message: " + e.getMessage());
            System.err.println("Error class: " + e.getClass().getName());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage() != null ? e.getMessage() : "Unknown error"
            ));
        }
    }


    /* ===========================================================
       UPDATE LESSON (AJAX)
    ============================================================ */
    @PostMapping("/{lessonId}/update-ajax")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateAjax(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            @ModelAttribute LessonDetailForm form,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        try {
            System.out.println("=== updateAjax called ===");
            System.out.println("Course ID: " + courseId);
            System.out.println("Lesson ID: " + lessonId);
            System.out.println("Form title: " + (form != null ? form.getTitle() : "null"));
            System.out.println("User: " + (userDetails != null ? userDetails.getUsername() : "null"));
            
            if (userDetails == null)
                return ResponseEntity.status(401).body(error("Not authenticated"));

            Course course = courseService.findByIdWithCreatedBy(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                return ResponseEntity.status(403).body(error("Not authorized"));

            System.out.println("Calling lessonService.updateWithDetails()...");
            Lesson updated = lessonService.updateWithDetails(lessonId, form, videoFile);
            System.out.println("✅ Lesson updated successfully");

            // Convert related items to JSON DTO (handle nulls)
            List<Map<String,String>> grammars = grammarService.findByLesson(updated).stream().map(g -> {
                    Map<String, String> map = new java.util.HashMap<>();
                    map.put("title", g.getTitle() != null ? g.getTitle() : "");
                    map.put("structure", g.getStructure() != null ? g.getStructure() : "");
                    map.put("meaning", g.getMeaning() != null ? g.getMeaning() : "");
                    map.put("usage", g.getUsage() != null ? g.getUsage() : "");
                    map.put("example", g.getExample() != null ? g.getExample() : "");
                    return map;
            }).toList();

            List<Map<String,String>> kanjis = kanjiService.findByLesson(updated).stream().map(k -> {
                    Map<String, String> map = new java.util.HashMap<>();
                    map.put("character", k.getCharacter() != null ? k.getCharacter() : "");
                    map.put("onyomi", k.getOnyomi() != null ? k.getOnyomi() : "");
                    map.put("kunyomi", k.getKunyomi() != null ? k.getKunyomi() : "");
                    map.put("meaning", k.getMeaning() != null ? k.getMeaning() : "");
                    return map;
            }).toList();

            List<Map<String,String>> vocabularies = vocabularyService.findByLesson(updated).stream().map(v -> {
                    Map<String, String> map = new java.util.HashMap<>();
                    map.put("word", v.getWord() != null ? v.getWord() : "");
                    map.put("meaning", v.getMeaning() != null ? v.getMeaning() : "");
                    map.put("reading", v.getReading() != null ? v.getReading() : "");
                    map.put("example", v.getExample() != null ? v.getExample() : "");
                    return map;
            }).toList();

            System.out.println("Returning success response");
            Map<String, Object> lessonData = new java.util.HashMap<>();
            lessonData.put("lessonID", updated.getLessonID());
            lessonData.put("title", updated.getTitle() != null ? updated.getTitle() : "");
            lessonData.put("description", updated.getDescription() != null ? updated.getDescription() : "");
            lessonData.put("videoUrl", updated.getVideoUrl() != null ? updated.getVideoUrl() : "");
            lessonData.put("grammars", grammars);
            lessonData.put("kanjis", kanjis);
            lessonData.put("vocabularies", vocabularies);
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("lesson", lessonData);
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("❌ Error in updateAjax:");
            System.err.println("Error message: " + e.getMessage());
            System.err.println("Error class: " + e.getClass().getName());
            e.printStackTrace();
            return ResponseEntity.status(500).body(error(e.getMessage() != null ? e.getMessage() : "Unknown error"));
        }
    }


    /* ===========================================================
       LOAD LESSONS WITH PAGINATION
    ============================================================ */
    @GetMapping("/list")
    @ResponseBody
    public ResponseEntity<?> listLessons(
            @PathVariable Integer courseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size) {
        
        try {
            System.out.println("=== listLessons (paginated) called ===");
            System.out.println("Course ID: " + courseId);
            System.out.println("Page: " + page + ", Size: " + size);

            Optional<Course> courseOpt = courseService.findByIdWithCreatedBy(courseId);
            if (courseOpt.isEmpty()) {
                System.err.println("❌ Course not found: " + courseId);
                return ResponseEntity.status(404).body(Map.of(
                    "error", true,
                    "message", "Course not found"
                ));
            }
            
            Course course = courseOpt.get();
            System.out.println("Course found: " + (course.getTitle() != null ? course.getTitle() : "null"));

            // Create pageable request
            Pageable pageable = PageRequest.of(page, size);
            Page<Lesson> lessonPage = lessonService.findByCourse(course, pageable);
            
            System.out.println("Total lessons: " + lessonPage.getTotalElements());
            System.out.println("Total pages: " + lessonPage.getTotalPages());
            System.out.println("Current page: " + lessonPage.getNumber());
            System.out.println("Lessons in current page: " + lessonPage.getContent().size());
            
            List<Map<String, Object>> lessonList = new ArrayList<>();

            for (Lesson l : lessonPage.getContent()) {
                try {
                    if (l == null) {
                        System.err.println("  ⚠️ Skipping null lesson");
                        continue;
                    }
                    
                    System.out.println("Processing lesson: " + (l.getLessonID() != null ? l.getLessonID() : "null") + " - " + (l.getTitle() != null ? l.getTitle() : "null"));

                    Map<String, Object> item = new HashMap<>();
                    item.put("lessonID", l.getLessonID() != null ? l.getLessonID() : 0);
                    item.put("title", l.getTitle() != null ? l.getTitle() : "");
                    item.put("description", l.getDescription() != null ? l.getDescription() : "");
                    item.put("videoUrl", l.getVideoUrl() != null ? l.getVideoUrl() : "");

                    try {
                        // Convert grammar to JSON DTO (handle nulls)
                        System.out.println("  Loading grammars...");
                        List<Grammar> grammars = grammarService.findByLesson(l);
                        System.out.println("  Grammars count: " + (grammars != null ? grammars.size() : 0));
                        item.put("grammars", (grammars != null ? grammars : new ArrayList<Grammar>()).stream()
                            .filter(g -> g != null)
                            .map((Grammar g) -> {
                                Map<String, String> grammarMap = new HashMap<>();
                                grammarMap.put("title", g.getTitle() != null ? g.getTitle() : "");
                                grammarMap.put("structure", g.getStructure() != null ? g.getStructure() : "");
                                grammarMap.put("meaning", g.getMeaning() != null ? g.getMeaning() : "");
                                grammarMap.put("usage", g.getUsage() != null ? g.getUsage() : "");
                                grammarMap.put("example", g.getExample() != null ? g.getExample() : "");
                                return grammarMap;
                            }).toList());

                        // Convert kanji to JSON DTO (handle nulls)
                        System.out.println("  Loading kanjis...");
                        List<Kanji> kanjis = kanjiService.findByLesson(l);
                        System.out.println("  Kanjis count: " + (kanjis != null ? kanjis.size() : 0));
                        item.put("kanjis", (kanjis != null ? kanjis : new ArrayList<Kanji>()).stream()
                            .filter(k -> k != null)
                            .map((Kanji k) -> {
                                Map<String, String> kanjiMap = new HashMap<>();
                                kanjiMap.put("character", k.getCharacter() != null ? k.getCharacter() : "");
                                kanjiMap.put("onyomi", k.getOnyomi() != null ? k.getOnyomi() : "");
                                kanjiMap.put("kunyomi", k.getKunyomi() != null ? k.getKunyomi() : "");
                                kanjiMap.put("meaning", k.getMeaning() != null ? k.getMeaning() : "");
                                return kanjiMap;
                            }).toList());

                        // Convert vocabulary to JSON DTO (handle nulls)
                        System.out.println("  Loading vocabularies...");
                        List<Vocabulary> vocabularies = vocabularyService.findByLesson(l);
                        System.out.println("  Vocabularies count: " + (vocabularies != null ? vocabularies.size() : 0));
                        item.put("vocabularies", (vocabularies != null ? vocabularies : new ArrayList<Vocabulary>()).stream()
                            .filter(v -> v != null)
                            .map((Vocabulary v) -> {
                                Map<String, String> vocabMap = new HashMap<>();
                                vocabMap.put("word", v.getWord() != null ? v.getWord() : "");
                                vocabMap.put("meaning", v.getMeaning() != null ? v.getMeaning() : "");
                                vocabMap.put("reading", v.getReading() != null ? v.getReading() : "");
                                vocabMap.put("example", v.getExample() != null ? v.getExample() : "");
                                return vocabMap;
                            }).toList());
                        
                    } catch (Exception ex) {
                        System.err.println("  ❌ Error loading lesson details: " + ex.getMessage());
                        ex.printStackTrace();
                        // Set empty lists on error
                        item.put("grammars", new ArrayList<>());
                        item.put("kanjis", new ArrayList<>());
                        item.put("vocabularies", new ArrayList<>());
                    }

                    lessonList.add(item);
                } catch (Exception ex) {
                    System.err.println("  ❌ Error processing lesson: " + ex.getMessage());
                    ex.printStackTrace();
                    // Skip this lesson and continue
                }
            }
            
            // Create response with pagination metadata
            Map<String, Object> response = new HashMap<>();
            response.put("lessons", lessonList);
            response.put("currentPage", lessonPage.getNumber());
            response.put("totalPages", lessonPage.getTotalPages());
            response.put("totalLessons", lessonPage.getTotalElements());
            response.put("pageSize", lessonPage.getSize());
            response.put("hasNext", lessonPage.hasNext());
            response.put("hasPrevious", lessonPage.hasPrevious());

            System.out.println("Response with " + lessonList.size() + " lessons");
            System.out.println("=== listLessons completed ===");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("❌ ERROR in listLessons:");
            System.err.println("Course ID: " + courseId);
            System.err.println("Error message: " + e.getMessage());
            System.err.println("Error class: " + e.getClass().getName());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "error", true,
                "message", "Failed to load lessons: " + (e.getMessage() != null ? e.getMessage() : "Unknown error")
            ));
        }
    }
    
    /* ===========================================================
       LOAD ALL LESSONS (NO PAGINATION) - FOR BACKWARD COMPATIBILITY
    ============================================================ */
    @GetMapping("/list-all")
    @ResponseBody
    public ResponseEntity<?> listAllLessons(@PathVariable Integer courseId) {
        
        try {
            System.out.println("=== listAllLessons called ===");
            System.out.println("Course ID: " + courseId);

            Optional<Course> courseOpt = courseService.findByIdWithCreatedBy(courseId);
            if (courseOpt.isEmpty()) {
                System.err.println("❌ Course not found: " + courseId);
                return ResponseEntity.status(404).body(Map.of(
                    "error", true,
                    "message", "Course not found"
                ));
            }
            
            Course course = courseOpt.get();
            System.out.println("Course found: " + (course.getTitle() != null ? course.getTitle() : "null"));

            List<Lesson> lessons = lessonService.findByCourse(course);
            System.out.println("Lessons count: " + lessons.size());
            
            List<Map<String, Object>> response = new ArrayList<>();

            for (Lesson l : lessons) {
                try {
                    if (l == null) {
                        System.err.println("  ⚠️ Skipping null lesson");
                        continue;
                    }
                    
                    System.out.println("Processing lesson: " + (l.getLessonID() != null ? l.getLessonID() : "null") + " - " + (l.getTitle() != null ? l.getTitle() : "null"));

                    Map<String, Object> item = new HashMap<>();
                    item.put("lessonID", l.getLessonID() != null ? l.getLessonID() : 0);
                    item.put("title", l.getTitle() != null ? l.getTitle() : "");
                    item.put("description", l.getDescription() != null ? l.getDescription() : "");
                    item.put("videoUrl", l.getVideoUrl() != null ? l.getVideoUrl() : "");

                    try {
                        // Convert grammar to JSON DTO (handle nulls)
                        System.out.println("  Loading grammars...");
                        List<Grammar> grammars = grammarService.findByLesson(l);
                        System.out.println("  Grammars count: " + (grammars != null ? grammars.size() : 0));
                        item.put("grammars", (grammars != null ? grammars : new ArrayList<Grammar>()).stream()
                            .filter(g -> g != null)
                            .map((Grammar g) -> {
                                Map<String, String> grammarMap = new HashMap<>();
                                grammarMap.put("title", g.getTitle() != null ? g.getTitle() : "");
                                grammarMap.put("structure", g.getStructure() != null ? g.getStructure() : "");
                                grammarMap.put("meaning", g.getMeaning() != null ? g.getMeaning() : "");
                                grammarMap.put("usage", g.getUsage() != null ? g.getUsage() : "");
                                grammarMap.put("example", g.getExample() != null ? g.getExample() : "");
                                return grammarMap;
                            }).toList());

                        // Convert kanji to JSON DTO (handle nulls)
                        System.out.println("  Loading kanjis...");
                        List<Kanji> kanjis = kanjiService.findByLesson(l);
                        System.out.println("  Kanjis count: " + (kanjis != null ? kanjis.size() : 0));
                        item.put("kanjis", (kanjis != null ? kanjis : new ArrayList<Kanji>()).stream()
                            .filter(k -> k != null)
                            .map((Kanji k) -> {
                                Map<String, String> kanjiMap = new HashMap<>();
                                kanjiMap.put("character", k.getCharacter() != null ? k.getCharacter() : "");
                                kanjiMap.put("onyomi", k.getOnyomi() != null ? k.getOnyomi() : "");
                                kanjiMap.put("kunyomi", k.getKunyomi() != null ? k.getKunyomi() : "");
                                kanjiMap.put("meaning", k.getMeaning() != null ? k.getMeaning() : "");
                                return kanjiMap;
                            }).toList());

                        // Convert vocabulary to JSON DTO (handle nulls)
                        System.out.println("  Loading vocabularies...");
                        List<Vocabulary> vocabularies = vocabularyService.findByLesson(l);
                        System.out.println("  Vocabularies count: " + (vocabularies != null ? vocabularies.size() : 0));
                        item.put("vocabularies", (vocabularies != null ? vocabularies : new ArrayList<Vocabulary>()).stream()
                            .filter(v -> v != null)
                            .map((Vocabulary v) -> {
                                Map<String, String> vocabMap = new HashMap<>();
                                vocabMap.put("word", v.getWord() != null ? v.getWord() : "");
                                vocabMap.put("meaning", v.getMeaning() != null ? v.getMeaning() : "");
                                vocabMap.put("reading", v.getReading() != null ? v.getReading() : "");
                                vocabMap.put("example", v.getExample() != null ? v.getExample() : "");
                                return vocabMap;
                            }).toList());
                        
                    } catch (Exception ex) {
                        System.err.println("  ❌ Error loading lesson details: " + ex.getMessage());
                        ex.printStackTrace();
                        // Set empty lists on error
                        item.put("grammars", new ArrayList<>());
                        item.put("kanjis", new ArrayList<>());
                        item.put("vocabularies", new ArrayList<>());
                    }

                    response.add(item);
                } catch (Exception ex) {
                    System.err.println("  ❌ Error processing lesson: " + ex.getMessage());
                    ex.printStackTrace();
                    // Skip this lesson and continue
                }
            }

            System.out.println("Response size: " + response.size());
            System.out.println("=== listLessons completed ===");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("❌ ERROR in listLessons:");
            System.err.println("Course ID: " + courseId);
            System.err.println("Error message: " + e.getMessage());
            System.err.println("Error class: " + e.getClass().getName());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "error", true,
                "message", "Failed to load lessons: " + (e.getMessage() != null ? e.getMessage() : "Unknown error")
            ));
        }
    }

    /* ===========================================================
       CHECK IF COURSE HAS LESSONS WITHOUT QUIZ
       (For enforcing: each lesson must have at least one quiz)
    ============================================================ */
    @GetMapping("/has-missing-quiz")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> hasMissingQuiz(@PathVariable Integer courseId) {
        try {
            Optional<Course> courseOpt = courseService.findByIdWithCreatedBy(courseId);
            if (courseOpt.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of(
                        "success", false,
                        "message", "Course not found"
                ));
            }

            Course course = courseOpt.get();
            boolean hasMissing = lessonService.hasLessonsWithoutQuiz(course);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "hasMissingQuiz", hasMissing
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", e.getMessage() != null ? e.getMessage() : "Unknown error"
            ));
        }
    }


    /* ===========================================================
       VIEW LESSON DETAIL
    ============================================================ */
    @GetMapping("/{lessonId}/detail")
    public String viewLessonDetail(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            Model model,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Lesson lesson = lessonService.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

        if (!lesson.getCourse().getCourseID().equals(courseId)) {
            throw new IllegalArgumentException("Lesson does not belong to this course");
        }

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
        boolean isEnrolled = enrollmentService.isEnrolled(user, courseId);
        
        // Only allow owner or enrolled users to view lesson
        if (!isOwner && !isEnrolled) {
            return "redirect:/courses/detail/" + courseId + 
                   "?error=You must enroll in this course to view lessons";
        }

        model.addAttribute("lesson", lesson);
        model.addAttribute("grammars", grammarService.findByLesson(lesson));
        model.addAttribute("kanjis", kanjiService.findByLesson(lesson));
        model.addAttribute("vocabularies", vocabularyService.findByLesson(lesson));
        model.addAttribute("quizzes", quizService.findByLesson(lesson));
        model.addAttribute("isOwner", isOwner);
        
        // Kiểm tra xem lesson có video hay không
        boolean hasVideo = (lesson.getVideoUrl() != null && !lesson.getVideoUrl().isEmpty());
        model.addAttribute("hasVideo", hasVideo);
        
        // Kiểm tra xem video đã được xem hết chưa (chỉ cho student, owner luôn được phép)
        boolean videoWatched = true; // Mặc định là true cho owner
        if (!isOwner && isEnrolled) {
            videoWatched = progressService.isVideoWatched(user, lesson);
        }
        model.addAttribute("videoWatched", videoWatched);
        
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
            return "redirect:/courses/detail/" + courseId + "?error=" + 
                   java.net.URLEncoder.encode(accessDeniedMessage, java.nio.charset.StandardCharsets.UTF_8);
        }
        
        model.addAttribute("canAccessLesson", canAccessLesson);
        model.addAttribute("accessDeniedMessage", accessDeniedMessage);
        
        // Kiểm tra xem có thể truy cập next lesson không (cần pass quiz của lesson hiện tại)
        boolean canAccessNextLesson = true;
        if (nextLesson != null && !isOwner && isEnrolled) {
            boolean currentLessonQuizPassed = quizResultService.checkLessonQuizPassed(
                user.getUserID(), 
                lesson.getLessonID()
            );
            canAccessNextLesson = currentLessonQuizPassed;
        }
        model.addAttribute("canAccessNextLesson", canAccessNextLesson);

        return "Lesson/detail";
    }

    /* ===========================================================
       GET NEXT LESSON INFO (API)
    ============================================================ */
    @GetMapping("/{lessonId}/next")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getNextLessonInfo(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (userDetails == null) {
                response.put("success", false);
                response.put("message", "User not authenticated");
                return ResponseEntity.status(401).body(response);
            }
            
            User user = userDetails.getUser();
            Lesson lesson = lessonService.findById(lessonId)
                    .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));
            
            Course course = courseService.findById(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));
            
            // Find next lesson
            Lesson nextLesson = lessonService.findNextLesson(lesson);
            
            if (nextLesson == null) {
                response.put("success", false);
                response.put("message", "No next lesson found");
                response.put("data", Map.of("nextLessonId", null, "canAccess", false, "hasQuiz", false));
                return ResponseEntity.ok(response);
            }
            
            // Check if next lesson has quiz
            boolean nextLessonHasQuiz = false;
            try {
                java.util.List<com.mycompany.sentry.entity.Quiz> nextLessonQuizzes = quizService.findByLesson(nextLesson);
                nextLessonHasQuiz = (nextLessonQuizzes != null && !nextLessonQuizzes.isEmpty());
            } catch (Exception e) {
                System.err.println("ERROR checking quiz for nextLesson: " + e.getMessage());
                nextLessonHasQuiz = false;
            }
            
            // Check if user can access next lesson
            boolean isOwner = course.getCreatedBy().getUserID().equals(user.getUserID());
            boolean isEnrolled = enrollmentService.isEnrolled(user, courseId);
            boolean canAccessNextLesson = true;
            
            if (nextLesson != null && !isOwner && isEnrolled) {
                boolean currentLessonQuizPassed = quizResultService.checkLessonQuizPassed(
                    user.getUserID(), 
                    lesson.getLessonID()
                );
                canAccessNextLesson = currentLessonQuizPassed;
            }
            
            // If next lesson doesn't have quiz, student cannot access it
            if (!nextLessonHasQuiz && !isOwner) {
                canAccessNextLesson = false;
            }
            
            response.put("success", true);
            response.put("data", Map.of(
                "nextLessonId", nextLesson.getLessonID(),
                "canAccess", canAccessNextLesson,
                "hasQuiz", nextLessonHasQuiz
            ));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /* ===========================================================
       DELETE LESSON (AJAX)
    ============================================================ */
    @DeleteMapping("/{lessonId}/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteLesson(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        try {
            if (userDetails == null)
                return ResponseEntity.status(401).body(error("Not authenticated"));

            Course course = courseService.findByIdWithCreatedBy(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                return ResponseEntity.status(403).body(error("Not authorized"));

            lessonService.delete(lessonId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Lesson deleted successfully"
            ));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(error(e.getMessage()));
        }
    }


    /* ===========================================================
       DELETE LESSON (FORM POST - for detail page)
    ============================================================ */
    @PostMapping("/{lessonId}/delete")
    public String deleteLessonForm(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null)
            return "redirect:/login";

        try {
            Course course = courseService.findByIdWithCreatedBy(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                throw new AccessDeniedException("Not authorized");

            lessonService.delete(lessonId);

            return "redirect:/courses/detail/" + courseId + "?success=Lesson deleted successfully";

        } catch (Exception e) {
            e.printStackTrace();
            // Use simple error message to avoid URL encoding issues
            return "redirect:/courses/" + courseId + "/lessons/" + lessonId + "/detail?error=Failed to delete lesson";
        }
    }


    /* ===========================================================
       UTIL: ERROR RESPONSE
    ============================================================ */
    private Map<String, Object> error(String msg) {
        return Map.of("success", false, "message", msg);
    }

    /* ===========================================================
       CREATE LESSON (JSON) - For large data without file upload
    ============================================================ */
    @PostMapping("/create-ajax-json")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createAjaxJson(
            @PathVariable Integer courseId,
            @RequestBody LessonDetailForm form) {

        try {
            System.out.println("=== createAjaxJson called ===");
            System.out.println("Course ID: " + courseId);
            System.out.println("Form title: " + form.getTitle());
            
            if (form.getTitle() == null || form.getTitle().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Title is required"
                ));
            }
            
            Lesson lesson = lessonService.createWithDetails(form, courseId, null);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "lessonId", lesson.getLessonID(),
                    "title", lesson.getTitle()
            ));

        } catch (Exception e) {
            System.err.println("❌ Error in createAjaxJson:");
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage() != null ? e.getMessage() : "Unknown error"
            ));
        }
    }

    /* ===========================================================
       UPDATE LESSON (JSON) - For large data without file upload
    ============================================================ */
    @PostMapping("/{lessonId}/update-ajax-json")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateAjaxJson(
            @PathVariable Integer courseId,
            @PathVariable Integer lessonId,
            @RequestBody LessonDetailForm form,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        try {
            System.out.println("=== updateAjaxJson called ===");
            System.out.println("Lesson ID: " + lessonId);
            
            if (userDetails == null)
                return ResponseEntity.status(401).body(error("Not authenticated"));

            Course course = courseService.findByIdWithCreatedBy(courseId)
                    .orElseThrow(() -> new IllegalArgumentException("Course not found"));

            if (!course.getCreatedBy().getUserID().equals(userDetails.getUser().getUserID()))
                return ResponseEntity.status(403).body(error("Not authorized"));

            Lesson updated = lessonService.updateWithDetails(lessonId, form, null);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "lessonId", updated.getLessonID(),
                    "title", updated.getTitle()
            ));

        } catch (Exception e) {
            System.err.println("❌ Error in updateAjaxJson:");
            e.printStackTrace();
            return ResponseEntity.badRequest().body(error(e.getMessage()));
        }
    }
}