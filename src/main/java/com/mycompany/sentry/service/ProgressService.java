package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.entity.Lesson;
import com.mycompany.sentry.entity.Progress;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.ProgressRepository;
import com.mycompany.sentry.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProgressService {

    @Autowired
    private ProgressRepository progressRepository;
    
    @Autowired
    private QuizResultService quizResultService;
    
    @Autowired
    private QuizRepository quizRepository;

    /**
     * Lấy progress của user cho một lesson cụ thể
     */
    @Transactional(readOnly = true)
    public Integer getProgressForLesson(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            return 0;
        }
        
        Optional<Progress> progress = progressRepository.findByUserAndLesson(user, lesson);
        return progress.map(Progress::getCompletionPercent).orElse(0);
    }

    /**
     * Cập nhật hoặc tạo mới progress cho một lesson
     */
    @Transactional
    public Progress updateProgress(User user, Lesson lesson, Integer completionPercent) {
        if (user == null || lesson == null) {
            throw new IllegalArgumentException("User and Lesson must not be null");
        }

        // Đảm bảo completionPercent trong khoảng 0-100
        if (completionPercent < 0) completionPercent = 0;
        if (completionPercent > 100) completionPercent = 100;

        Optional<Progress> existingProgress = progressRepository.findByUserAndLesson(user, lesson);
        
        Progress progress;
        if (existingProgress.isPresent()) {
            progress = existingProgress.get();
            // Chỉ cập nhật nếu progress mới cao hơn
            if (completionPercent > progress.getCompletionPercent()) {
                progress.setCompletionPercent(completionPercent);
            }
        } else {
            progress = new Progress();
            progress.setUser(user);
            progress.setLesson(lesson);
            progress.setCourse(lesson.getCourse());
            progress.setCompletionPercent(completionPercent);
        }
        
        return progressRepository.save(progress);
    }

    /**
     * Kiểm tra xem video đã được xem hết chưa
     * Video được coi là đã xem khi progress >= 50%
     */
    @Transactional(readOnly = true)
    public boolean isVideoWatched(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            return false;
        }
        
        // Nếu lesson không có video, coi như đã xem
        if (lesson.getVideoUrl() == null || lesson.getVideoUrl().isEmpty()) {
            return true;
        }
        
        Integer progress = getProgressForLesson(user, lesson);
        // Progress >= 50% nghĩa là video đã được xem (50% = video watched, 100% = lesson completed)
        return progress >= 50;
    }
    
    /**
     * Kiểm tra xem quiz đã được pass chưa (>= 70%)
     * Query trực tiếp từ database để tránh vấn đề lazy loading
     * Nếu lesson không có quiz, coi như đã pass
     */
    @Transactional(readOnly = true)
    public boolean isQuizPassed(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            return false;
        }
        
        // Kiểm tra xem lesson có quiz không bằng cách query từ database
        // Sử dụng QuizRepository để tránh vấn đề lazy loading
        List<com.mycompany.sentry.entity.Quiz> quizzes = quizRepository.findByLesson_LessonID(lesson.getLessonID());
        
        if (quizzes == null || quizzes.isEmpty()) {
            // Nếu lesson không có quiz, coi như đã pass
            return true;
        }
        
        // Nếu có quiz, kiểm tra xem đã pass chưa
        return quizResultService.checkLessonQuizPassed(user.getUserID(), lesson.getLessonID());
    }
    
    /**
     * Kiểm tra xem lesson đã hoàn thành chưa
     * Lesson được coi là hoàn thành khi:
     * 1. Video đã được xem hết (hoặc lesson không có video)
     * 2. Quiz đã được pass >= 70% (hoặc lesson không có quiz)
     */
    @Transactional(readOnly = true)
    public boolean isLessonCompleted(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            return false;
        }
        
        boolean videoWatched = isVideoWatched(user, lesson);
        boolean quizPassed = isQuizPassed(user, lesson);
        
        return videoWatched && quizPassed;
    }
    
    /**
     * Đánh dấu video đã được xem
     * Nếu quiz đã pass, tự động đánh dấu lesson hoàn thành
     */
    @Transactional
    public Progress markVideoAsWatched(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            throw new IllegalArgumentException("User and Lesson must not be null");
        }
        
        // Đánh dấu video đã xem (50%)
        Progress progress = updateProgress(user, lesson, 50);
        
        // Kiểm tra xem quiz đã pass chưa
        if (isQuizPassed(user, lesson)) {
            // Nếu quiz đã pass, đánh dấu lesson hoàn thành
            progress = updateProgress(user, lesson, 100);
        }
        
        return progress;
    }
    
    /**
     * Đánh dấu quiz đã pass
     * Nếu video đã được xem, tự động đánh dấu lesson hoàn thành
     */
    @Transactional
    public Progress markQuizAsPassed(User user, Lesson lesson) {
        if (user == null || lesson == null) {
            throw new IllegalArgumentException("User and Lesson must not be null");
        }
        
        // Kiểm tra xem video đã được xem chưa
        boolean videoWatched = isVideoWatched(user, lesson);
        
        if (videoWatched) {
            // Nếu video đã xem, đánh dấu lesson hoàn thành
            return updateProgress(user, lesson, 100);
        } else {
            // Nếu video chưa xem, chỉ cập nhật progress nếu chưa có
            // Giữ nguyên progress hiện tại (có thể là 0% hoặc 50% nếu video đã xem)
            Integer currentProgress = getProgressForLesson(user, lesson);
            if (currentProgress < 50) {
                // Nếu chưa có progress, tạo progress mới với 0% (chờ video được xem)
                Optional<Progress> existingProgress = progressRepository.findByUserAndLesson(user, lesson);
                if (existingProgress.isPresent()) {
                    return existingProgress.get();
                } else {
                    // Tạo progress mới với 0% (chưa xem video)
                    // Đảm bảo course được load trước để tránh lazy loading issue
                    Course course = lesson.getCourse();
                    if (course == null) {
                        throw new IllegalStateException("Lesson must have a course");
                    }
                    
                    Progress progress = new Progress();
                    progress.setUser(user);
                    progress.setLesson(lesson);
                    progress.setCourse(course);
                    progress.setCompletionPercent(0);
                    return progressRepository.save(progress);
                }
            }
            // Nếu đã có progress >= 50%, trả về progress hiện tại
            Optional<Progress> existingProgress = progressRepository.findByUserAndLesson(user, lesson);
            return existingProgress.orElseGet(() -> {
                // Fallback: tạo progress mới nếu không tìm thấy
                Course course = lesson.getCourse();
                if (course == null) {
                    throw new IllegalStateException("Lesson must have a course");
                }
                Progress progress = new Progress();
                progress.setUser(user);
                progress.setLesson(lesson);
                progress.setCourse(course);
                progress.setCompletionPercent(50);
                return progressRepository.save(progress);
            });
        }
    }
    
    /**
     * Đánh dấu lesson là đã hoàn thành (100%)
     * Chỉ đánh dấu khi cả video đã xem và quiz đã pass
     */
    @Transactional
    public Progress markLessonAsCompleted(User user, Lesson lesson) {
        if (isLessonCompleted(user, lesson)) {
            return updateProgress(user, lesson, 100);
        } else {
            // Nếu chưa đủ điều kiện, không đánh dấu hoàn thành
            throw new IllegalStateException("Lesson cannot be completed: video not watched or quiz not passed");
        }
    }
    
    /**
     * Tính phần trăm hoàn thành của toàn bộ khóa học
     * Dựa trên số bài học đã hoàn thành (video watched AND quiz passed >= 70%)
     */
    @Transactional(readOnly = true)
    public Integer calculateCourseProgress(User user, Course course, List<Lesson> allLessons) {
        if (user == null || course == null || allLessons == null || allLessons.isEmpty()) {
            return 0;
        }
        
        // Đếm số bài đã hoàn thành (video watched AND quiz passed >= 70%)
        long completedLessons = allLessons.stream()
            .filter(lesson -> isLessonCompleted(user, lesson))
            .count();
        
        // Tính phần trăm: (Số bài hoàn thành / Tổng số bài) * 100
        int courseProgress = (int) ((completedLessons * 100) / allLessons.size());
        
        return courseProgress;
    }
    
    /**
     * Lấy thông tin chi tiết về progress của khóa học
     * Lesson được coi là hoàn thành khi cả video đã xem và quiz đã pass >= 70%
     */
    @Transactional(readOnly = true)
    public CourseProgressInfo getCourseProgressInfo(User user, Course course, List<Lesson> allLessons) {
        if (user == null || course == null || allLessons == null) {
            return new CourseProgressInfo(0, 0, 0);
        }
        
        int totalLessons = allLessons.size();
        
        // Đếm số bài đã hoàn thành (video watched AND quiz passed >= 70%)
        long completedLessons = allLessons.stream()
            .filter(lesson -> isLessonCompleted(user, lesson))
            .count();
        
        int courseProgress = totalLessons > 0 ? 
            (int) ((completedLessons * 100) / totalLessons) : 0;
        
        return new CourseProgressInfo(courseProgress, (int) completedLessons, totalLessons);
    }
    
    /**
     * Inner class để lưu thông tin progress của khóa học
     */
    public static class CourseProgressInfo {
        public final int progressPercent;
        public final int completedLessons;
        public final int totalLessons;
        
        public CourseProgressInfo(int progressPercent, int completedLessons, int totalLessons) {
            this.progressPercent = progressPercent;
            this.completedLessons = completedLessons;
            this.totalLessons = totalLessons;
        }
    }
}

