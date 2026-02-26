package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.CourseStatisticsDTO;
import com.mycompany.sentry.entity.Course;
import com.mycompany.sentry.repository.CourseRepository;
import com.mycompany.sentry.repository.EnrollmentRepository;
import com.mycompany.sentry.repository.LessonRepository;
import com.mycompany.sentry.repository.QuizRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseStatisticsService {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Transactional(readOnly = true)
    public CourseStatisticsDTO getCourseStatistics(Integer courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        Long totalEnrollments = enrollmentRepository.countByCourseId(courseId);
        Long totalLessons = lessonRepository.countByCourseId(courseId);
        Long totalQuizzes = quizRepository.countByCourseId(courseId);

        return new CourseStatisticsDTO(
                courseId,
                course.getTitle(),
                totalEnrollments,
                totalLessons,
                totalQuizzes
        );
    }
}
