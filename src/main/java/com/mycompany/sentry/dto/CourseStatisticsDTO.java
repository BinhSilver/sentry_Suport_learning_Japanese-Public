package com.mycompany.sentry.dto;

public class CourseStatisticsDTO {
    private Integer courseId;
    private String courseTitle;
    private Long totalEnrollments;
    private Long totalLessons;
    private Long totalQuizzes;

    public CourseStatisticsDTO() {
    }

    public CourseStatisticsDTO(Integer courseId, String courseTitle, Long totalEnrollments, Long totalLessons, Long totalQuizzes) {
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.totalEnrollments = totalEnrollments;
        this.totalLessons = totalLessons;
        this.totalQuizzes = totalQuizzes;
    }

    public Integer getCourseId() {
        return courseId;
    }

    public void setCourseId(Integer courseId) {
        this.courseId = courseId;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public void setCourseTitle(String courseTitle) {
        this.courseTitle = courseTitle;
    }

    public Long getTotalEnrollments() {
        return totalEnrollments;
    }

    public void setTotalEnrollments(Long totalEnrollments) {
        this.totalEnrollments = totalEnrollments;
    }

    public Long getTotalLessons() {
        return totalLessons;
    }

    public void setTotalLessons(Long totalLessons) {
        this.totalLessons = totalLessons;
    }

    public Long getTotalQuizzes() {
        return totalQuizzes;
    }

    public void setTotalQuizzes(Long totalQuizzes) {
        this.totalQuizzes = totalQuizzes;
    }
}
