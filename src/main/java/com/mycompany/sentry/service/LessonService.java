package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.entity.*;
import com.mycompany.sentry.repository.*;
import com.mycompany.sentry.util.FileStorageUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class LessonService {

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseService courseService;  // Added to use eager fetch

    @Autowired
    private GrammarRepository grammarRepository;

    @Autowired
    private KanjiRepository kanjiRepository;

    @Autowired
    private VocabularyRepository vocabularyRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private UserAnswerRepository userAnswerRepository;

    @Autowired
    private ProgressRepository progressRepository;

    @Autowired
    private AwsS3Service awsS3Service;


    // ==========================
    // BASIC GETTERS
    // ==========================
    public List<Lesson> findAll() {
        return lessonRepository.findAll();
    }

    public Optional<Lesson> findById(Integer id) {
        return lessonRepository.findById(id);
    }

    public List<Lesson> findByCourse(Course course) {
        return lessonRepository.findByCourse(course);
    }

    public List<Lesson> findByCourseId(Integer courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        return lessonRepository.findByCourse(course);
    }

    // Pagination support
    public Page<Lesson> findByCourse(Course course, Pageable pageable) {
        return lessonRepository.findByCourse(course, pageable);
    }

    public Page<Lesson> findByCourseId(Integer courseId, Pageable pageable) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        return lessonRepository.findByCourse(course, pageable);
    }

    /**
     * Kiểm tra trong 1 course có lesson nào chưa có quiz hay không
     * Dùng cho nghiệp vụ: mỗi lesson phải có ít nhất 1 quiz
     */
    @Transactional(readOnly = true)
    public boolean hasLessonsWithoutQuiz(Course course) {
        if (course == null) return false;

        List<Lesson> lessons = lessonRepository.findByCourse(course);
        if (lessons == null || lessons.isEmpty()) {
            return false;
        }

        for (Lesson lesson : lessons) {
            if (lesson == null || lesson.getLessonID() == null) continue;
            List<Quiz> quizzes = quizRepository.findByLesson_LessonID(lesson.getLessonID());
            if (quizzes == null || quizzes.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Find the next lesson in the same course
     * Returns null if current lesson is the last one
     */
    public Lesson findNextLesson(Lesson currentLesson) {
        if (currentLesson == null) return null;
        
        List<Lesson> allLessons = lessonRepository.findByCourse(currentLesson.getCourse());
        
        // Find current lesson index
        int currentIndex = -1;
        for (int i = 0; i < allLessons.size(); i++) {
            if (allLessons.get(i).getLessonID().equals(currentLesson.getLessonID())) {
                currentIndex = i;
                break;
            }
        }
        
        // Return next lesson if exists
        if (currentIndex >= 0 && currentIndex < allLessons.size() - 1) {
            return allLessons.get(currentIndex + 1);
        }
        
        return null;
    }

    /**
     * Find the previous lesson in the same course
     * Returns null if current lesson is the first one
     */
    public Lesson findPreviousLesson(Lesson currentLesson) {
        if (currentLesson == null) return null;
        
        List<Lesson> allLessons = lessonRepository.findByCourse(currentLesson.getCourse());
        
        // Find current lesson index
        int currentIndex = -1;
        for (int i = 0; i < allLessons.size(); i++) {
            if (allLessons.get(i).getLessonID().equals(currentLesson.getLessonID())) {
                currentIndex = i;
                break;
            }
        }
        
        // Return previous lesson if exists
        if (currentIndex > 0) {
            return allLessons.get(currentIndex - 1);
        }
        
        return null;
    }


    // ==========================
    // CREATE SIMPLE LESSON (UI cũ)
    // ==========================
    @Transactional
    public Lesson create(LessonForm form, MultipartFile file) {

        Course course = courseRepository.findById(form.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setTitle(form.getTitle());
        lesson.setDescription(form.getDescription());
        lesson.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));

        // Upload attachment file nếu có
        if (file != null && !file.isEmpty()) {
            try {
                String filePath = FileStorageUtil.saveLessonFile(file, course.getCourseID());
                lesson.setFileUrl(filePath);
                lesson.setFileName(file.getOriginalFilename());
                lesson.setFileSize(file.getSize());
            } catch (Exception e) {
                throw new RuntimeException("Error uploading file: " + e.getMessage(), e);
            }
        }

        return lessonRepository.save(lesson);
    }


    // ==========================
    // UPDATE SIMPLE LESSON
    // ==========================
    @Transactional
    public Lesson update(Integer lessonId, LessonForm form, MultipartFile file) {

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

        lesson.setTitle(form.getTitle());
        lesson.setDescription(form.getDescription());
        lesson.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));

        // Upload file mới (nếu có)
        if (file != null && !file.isEmpty()) {

            // Delete old file
            if (lesson.getFileUrl() != null) {
                FileStorageUtil.deleteFile(lesson.getFileUrl());
            }

            try {
                Integer courseId = lesson.getCourse().getCourseID();
                String filePath = FileStorageUtil.saveLessonFile(file, courseId);
                lesson.setFileUrl(filePath);
                lesson.setFileName(file.getOriginalFilename());
                lesson.setFileSize(file.getSize());
            } catch (Exception e) {
                throw new RuntimeException("Error uploading file: " + e.getMessage(), e);
            }
        }

        return lessonRepository.save(lesson);
    }


    // ==========================
    // DELETE LESSON
    // ==========================
    @Transactional
    public void delete(Integer id) {

        // Delete Progress first (to avoid foreign key constraint)
        progressRepository.deleteByLessonId(id);

        // Delete UserAnswers (to avoid foreign key constraint)
        List<Quiz> quizzes = quizRepository.findByLesson_LessonID(id);
        for (Quiz quiz : quizzes) {
            userAnswerRepository.deleteByQuizId(quiz.getQuizID());
        }

        // Delete entire lesson folder from S3 (course/lesson/{lessonId}/)
        System.out.println("Deleting lesson folder from S3 for lesson ID: " + id);
        awsS3Service.deleteLessonFolder(id);

        // Now delete lesson (cascade will delete Quiz, Question, Answer, Grammar, Kanji, Vocabulary)
        lessonRepository.deleteById(id);
    }


    // ======================================================
    // CREATE LESSON WITH FULL DETAILS (GRAMMAR, KANJI, VOCAB)
    // ======================================================
    @Transactional
    public Lesson createWithDetails(LessonDetailForm form, Integer courseId, MultipartFile videoFile) {

        // Use eager fetch via CourseService to avoid LazyInitializationException
        Course course = courseService.findByIdWithCreatedBy(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        // Create Lesson
        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setTitle(form.getTitle());
        lesson.setDescription(form.getDescription() != null ? form.getDescription() : "");
        lesson.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));

        // --- Video URL (text input)
        if (form.getVideoUrl() != null && !form.getVideoUrl().trim().isEmpty()) {
            lesson.setVideoUrl(form.getVideoUrl().trim());
        }

        // Save lesson first to get ID for S3 upload
        lesson = lessonRepository.save(lesson);

        // --- Upload video file to S3 (ghi đè URL nếu có file upload)
        if (videoFile != null && !videoFile.isEmpty()) {
            try {
                String s3Url = awsS3Service.uploadLessonVideo(videoFile, lesson.getLessonID());
                lesson.setVideoUrl(s3Url);
                lesson = lessonRepository.save(lesson);
            } catch (Exception e) {
                throw new RuntimeException("Error uploading video to S3: " + e.getMessage(), e);
            }
        }

        // Save Grammar, Kanji, Vocabulary
        saveGrammarItems(lesson, form.getGrammars());
        saveKanjiItems(lesson, form.getKanjis());
        saveVocabularyItems(lesson, form.getVocabularies());

        return lesson;
    }


    // ======================================================
    // UPDATE LESSON WITH FULL DETAILS (GRAMMAR, KANJI, VOCAB)
    // ======================================================
    @Transactional
    public Lesson updateWithDetails(Integer lessonId, LessonDetailForm form, MultipartFile videoFile) {

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));

        // Update basic info
        lesson.setTitle(form.getTitle());
        lesson.setDescription(form.getDescription() != null ? form.getDescription() : "");
        lesson.setIsHidden(Boolean.TRUE.equals(form.getIsHidden()));

        // --- Video URL (text input)
        if (form.getVideoUrl() != null && !form.getVideoUrl().trim().isEmpty()) {
            lesson.setVideoUrl(form.getVideoUrl().trim());
        }

        // --- Upload video file to S3 (ghi đè URL nếu có file upload)
        if (videoFile != null && !videoFile.isEmpty()) {
            // Delete entire lesson folder from S3 before uploading new video
            System.out.println("Deleting lesson folder from S3 before uploading new video for lesson ID: " + lesson.getLessonID());
            awsS3Service.deleteLessonFolder(lesson.getLessonID());
            
            try {
                String s3Url = awsS3Service.uploadLessonVideo(videoFile, lesson.getLessonID());
                lesson.setVideoUrl(s3Url);
            } catch (Exception e) {
                throw new RuntimeException("Error uploading video to S3: " + e.getMessage(), e);
            }
        }

        // Save lesson
        lesson = lessonRepository.save(lesson);

        // Delete old related data
        List<Grammar> oldGrammars = grammarRepository.findByLesson(lesson);
        grammarRepository.deleteAll(oldGrammars);

        List<Kanji> oldKanjis = kanjiRepository.findByLesson(lesson);
        kanjiRepository.deleteAll(oldKanjis);

        List<Vocabulary> oldVocabs = vocabularyRepository.findByLesson(lesson);
        vocabularyRepository.deleteAll(oldVocabs);

        // Save new data
        saveGrammarItems(lesson, form.getGrammars());
        saveKanjiItems(lesson, form.getKanjis());
        saveVocabularyItems(lesson, form.getVocabularies());

        return lesson;
    }


    // ======================================================
    // HELPER METHODS
    // ======================================================

    private void saveGrammarItems(Lesson lesson, List<GrammarForm> grammars) {
        if (grammars != null) {
            for (GrammarForm g : grammars) {
                if (g != null && g.getTitle() != null && !g.getTitle().trim().isEmpty()) {
                    Grammar grammar = new Grammar();
                    grammar.setLesson(lesson);
                    grammar.setTitle(g.getTitle());
                    grammar.setStructure(g.getStructure() != null ? g.getStructure() : "");
                    grammar.setMeaning(g.getMeaning() != null ? g.getMeaning() : "");
                    grammar.setUsage(g.getUsage() != null ? g.getUsage() : "");
                    grammar.setExample(g.getExample() != null ? g.getExample() : "");
                    grammarRepository.save(grammar);
                }

            }
        }
    }

    private void saveKanjiItems(Lesson lesson, List<KanjiForm> kanjis) {
        if (kanjis != null) {
            for (KanjiForm k : kanjis) {
                if (k != null && k.getCharacter() != null && !k.getCharacter().trim().isEmpty()) {
                    Kanji kanji = new Kanji();
                    kanji.setLesson(lesson);
                    kanji.setCharacter(k.getCharacter());
                    kanji.setOnyomi(k.getOnyomi() != null ? k.getOnyomi() : "");
                    kanji.setKunyomi(k.getKunyomi() != null ? k.getKunyomi() : "");
                    kanji.setMeaning(k.getMeaning() != null ? k.getMeaning() : "");
                    kanjiRepository.save(kanji);
                }
            }
        }
    }

    private void saveVocabularyItems(Lesson lesson, List<VocabularyForm> vocabularies) {
        if (vocabularies != null) {
            for (VocabularyForm v : vocabularies) {
                if (v != null && v.getWord() != null && !v.getWord().trim().isEmpty()) {
                    Vocabulary vc = new Vocabulary();
                    vc.setLesson(lesson);
                    vc.setWord(v.getWord());
                    vc.setMeaning(v.getMeaning() != null ? v.getMeaning() : "");
                    vc.setReading(v.getReading() != null ? v.getReading() : "");
                    vc.setExample(v.getExample() != null ? v.getExample() : "");
                    vc.setImagePath(v.getImagePath() != null ? v.getImagePath() : "");
                    vocabularyRepository.save(vc);
            }
        }
    }
}
}