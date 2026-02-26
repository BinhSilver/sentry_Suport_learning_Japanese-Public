package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.entity.*;
import com.mycompany.sentry.repository.FeedbackRepository;
import com.mycompany.sentry.repository.FeedbackVoteRepository;
import com.mycompany.sentry.repository.CourseRepository;
import com.mycompany.sentry.repository.EnrollmentRepository;
import com.mycompany.sentry.repository.LessonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class FeedbackService {

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private FeedbackVoteRepository feedbackVoteRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private ProgressService progressService;

    @Autowired
    private LessonRepository lessonRepository;

    // Create or update feedback
    @Transactional
    public FeedbackResponse createOrUpdateFeedback(User user, CreateFeedbackRequest request) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        // Check if user is enrolled in the course or is the owner
        boolean isEnrolled = enrollmentRepository.isEnrolled(user, request.getCourseId());
        boolean isOwner = course.getCreatedBy() != null &&
                         course.getCreatedBy().getUserID().equals(user.getUserID());

        if (!isEnrolled && !isOwner) {
            throw new IllegalArgumentException("You must be enrolled in this course to leave feedback");
        }

        // For enrolled students (not owners), check if they have completed 100% of the course
        if (isEnrolled && !isOwner) {
            List<Lesson> allLessons = lessonRepository.findByCourse(course);
            int courseProgress = progressService.calculateCourseProgress(user, course, allLessons);

            if (courseProgress < 100) {
                throw new IllegalArgumentException("You must complete 100% of the course before leaving feedback. Current progress: " + courseProgress + "%");
            }
        }

        // Validate rating and content are both provided
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars");
        }

        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("Comment is required. Please provide feedback content.");
        }

        // Check if user already has feedback for this course
        Optional<Feedback> existingFeedback = feedbackRepository.findByUserAndCourse(user, course);

        // If user already has feedback, prevent creating new one - use update endpoint instead
        if (existingFeedback.isPresent()) {
            throw new IllegalArgumentException("You have already submitted feedback for this course. You can edit your existing feedback.");
        }

        // Create new feedback
        Feedback feedback = new Feedback();
            feedback.setUser(user);
            feedback.setCourse(course);
            feedback.setRating(request.getRating());
            feedback.setContent(request.getContent());
            feedback.setCreatedAt(LocalDateTime.now());

        feedback = feedbackRepository.save(feedback);

        return convertToResponse(feedback, user.getUserID(), false);
    }

    // Get feedback for a course with pagination
    public FeedbackListResponse getCourseFeedbacks(Integer courseId, int page, int size, Integer currentUserId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Feedback> feedbackPage = feedbackRepository.findByCourse(course, pageable);

        List<FeedbackResponse> responses = feedbackPage.getContent().stream()
                .map(feedback -> convertToResponse(feedback, currentUserId, false))
                .collect(Collectors.toList());

        FeedbackListResponse response = new FeedbackListResponse();
        response.setFeedbacks(responses);
        response.setCurrentPage(feedbackPage.getNumber());
        response.setTotalPages(feedbackPage.getTotalPages());
        response.setTotalElements(feedbackPage.getTotalElements());
        response.setHasNext(feedbackPage.hasNext());
        response.setHasPrevious(feedbackPage.hasPrevious());

        return response;
    }

    // Get feedback summary for a course
    public FeedbackSummaryResponse getCourseFeedbackSummary(Integer courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        Double averageRating = feedbackRepository.getAverageRatingByCourse(course);
        Long totalFeedbacks = feedbackRepository.countByCourse(course);

        // Get rating distribution
        int[] distribution = new int[5];
        List<Feedback> feedbacks = feedbackRepository.findByCourseOrderByCreatedAtDesc(course);

        for (Feedback feedback : feedbacks) {
            if (feedback.getRating() >= 1 && feedback.getRating() <= 5) {
                distribution[feedback.getRating() - 1]++;
            }
        }

        FeedbackSummaryResponse response = new FeedbackSummaryResponse();
        response.setCourseId(courseId);
        response.setAverageRating(averageRating != null ? averageRating : 0.0);
        response.setTotalFeedbacks(totalFeedbacks);
        response.setRatingDistribution(distribution);

        // Calculate percentage of 5-star ratings
        if (totalFeedbacks > 0) {
            response.setPercentage((double) distribution[4] / totalFeedbacks * 100);
        } else {
            response.setPercentage(0.0);
        }

        return response;
    }

    // Delete feedback
    @Transactional
    public void deleteFeedback(Integer feedbackId, User user) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found"));

        if (!feedback.getUser().getUserID().equals(user.getUserID())) {
            throw new IllegalArgumentException("You can only delete your own feedback");
        }

        feedbackRepository.delete(feedback);
    }

    // Vote on feedback
    @Transactional
    public FeedbackResponse voteOnFeedback(Integer feedbackId, User user, VoteRequest request) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found"));

        // Check if user is trying to vote on their own feedback
        if (feedback.getUser().getUserID().equals(user.getUserID())) {
            throw new IllegalArgumentException("You cannot vote on your own feedback");
        }

        // Check if user is enrolled in the course or is the course owner
        boolean isEnrolled = enrollmentRepository.isEnrolled(user, feedback.getCourse().getCourseID());
        boolean isCourseOwner = feedback.getCourse().getCreatedBy() != null &&
                               feedback.getCourse().getCreatedBy().getUserID().equals(user.getUserID());

        if (!isEnrolled && !isCourseOwner) {
            throw new IllegalArgumentException("You must be enrolled in this course to vote on feedback");
        }

        // Check if user already voted
        Optional<FeedbackVote> existingVote = feedbackVoteRepository.findByFeedbackAndUser(feedback, user);

        if (existingVote.isPresent()) {
            FeedbackVote vote = existingVote.get();
            if (vote.getVoteType().equals(request.getVoteType())) {
                // Remove vote if same type
                feedbackVoteRepository.delete(vote);
            } else {
                // Change vote type
                vote.setVoteType(request.getVoteType());
                feedbackVoteRepository.save(vote);
            }
        } else {
            // Create new vote
            FeedbackVote vote = new FeedbackVote();
            vote.setFeedback(feedback);
            vote.setUser(user);
            vote.setVoteType(request.getVoteType());
            feedbackVoteRepository.save(vote);
        }

        // Reload feedback to get updated votes
        feedback = feedbackRepository.findById(feedbackId).get();
        return convertToResponse(feedback, user.getUserID(), false);
    }

    // Get user's feedback for a course
    public Optional<FeedbackResponse> getUserFeedbackForCourse(Integer courseId, User user) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        return feedbackRepository.findByUserAndCourse(user, course)
                .map(feedback -> convertToResponse(feedback, user.getUserID(), false));
    }

    // Get feedback by ID for editing (only owner can edit)
    public Optional<FeedbackResponse> getFeedbackForEditing(Integer feedbackId, User user) {
        Optional<Feedback> feedbackOpt = feedbackRepository.findById(feedbackId);

        if (feedbackOpt.isEmpty()) {
            return Optional.empty();
        }

        Feedback feedback = feedbackOpt.get();

        // Check if user owns this feedback
        if (!feedback.getUser().getUserID().equals(user.getUserID())) {
            throw new IllegalArgumentException("You can only edit your own feedback");
        }

        return Optional.of(convertToResponse(feedback, user.getUserID(), false));
    }

    // Update existing feedback content
    @Transactional
    public FeedbackResponse updateFeedbackContent(Integer feedbackId, User user, CreateFeedbackRequest request) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found"));

        // Check if user owns this feedback
        if (!feedback.getUser().getUserID().equals(user.getUserID())) {
            throw new IllegalArgumentException("You can only edit your own feedback");
        }

        // Validate rating and content are both provided
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars");
        }

        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("Comment is required. Please provide feedback content.");
        }

        // Update content and rating
        feedback.setContent(request.getContent());
        feedback.setRating(request.getRating());
        feedback.setUpdatedAt(LocalDateTime.now());

        feedback = feedbackRepository.save(feedback);

        return convertToResponse(feedback, user.getUserID(), true);
    }

    // Report inappropriate feedback (for now just mark as reported, admin can review later)
    @Transactional
    public void reportFeedback(Integer feedbackId, User user) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found"));

        // In a real application, you would save this report to a separate table
        // For now, we'll just log it or mark the feedback as reported
        // This is a placeholder for the reporting functionality
        System.out.println("User " + user.getUserID() + " reported feedback " + feedback.getFeedbackID());
    }

    // Helper method to convert Feedback entity to FeedbackResponse DTO
    private FeedbackResponse convertToResponse(Feedback feedback, Integer currentUserId, boolean isUpdate) {
        FeedbackResponse response = new FeedbackResponse();
        response.setFeedbackId(feedback.getFeedbackID());
        response.setUserId(feedback.getUser().getUserID());
        response.setUserName(feedback.getUser().getFullName());
        response.setUserAvatar(feedback.getUser().getAvatar());
        response.setCourseId(feedback.getCourse().getCourseID());
        response.setCourseTitle(feedback.getCourse().getTitle());
        response.setRating(feedback.getRating());
        response.setContent(feedback.getContent());
        response.setCreatedAt(feedback.getCreatedAt());
        response.setUpdatedAt(feedback.getUpdatedAt());
        response.setLikeCount(feedback.getLikeCount());
        response.setDislikeCount(feedback.getDislikeCount());

        // Set user vote if current user has voted
        if (currentUserId != null) {
            FeedbackVote userVote = feedback.getUserVote(currentUserId);
            response.setUserVote(userVote != null ? userVote.getVoteType() : null);
            response.setIsOwner(feedback.getUser().getUserID().equals(currentUserId));
        }

        return response;
    }

    // ==================== ADMIN METHODS ====================

    /**
     * Get all feedback for admin with filtering and pagination
     */
    public FeedbackListResponse getAllFeedbackAdmin(int page, int size, Integer courseId, Integer userId,
                                                   Integer rating, Boolean hasReports, String search,
                                                   String sortBy, String sortDir) {

        Sort sort = Sort.by(sortBy != null ? sortBy : "createdAt");
        if ("desc".equals(sortDir)) {
            sort = sort.descending();
        } else {
            sort = sort.ascending();
        }

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Feedback> feedbackPage;
        if (courseId != null || userId != null || rating != null || hasReports != null || (search != null && !search.isEmpty())) {
            feedbackPage = feedbackRepository.findAll(withFilters(courseId, userId, rating, hasReports, search), pageable);
        } else {
            feedbackPage = feedbackRepository.findAll(pageable);
        }

        List<FeedbackResponse> responses = feedbackPage.getContent().stream()
                .map(feedback -> convertToResponse(feedback, null, false))
                .collect(Collectors.toList());

        FeedbackListResponse response = new FeedbackListResponse();
        response.setFeedbacks(responses);
        response.setCurrentPage(feedbackPage.getNumber());
        response.setTotalPages(feedbackPage.getTotalPages());
        response.setTotalElements(feedbackPage.getTotalElements());
        response.setHasNext(feedbackPage.hasNext());
        response.setHasPrevious(feedbackPage.hasPrevious());

        return response;
    }

    private Specification<Feedback> withFilters(Integer courseId, Integer userId, Integer rating,
                                                Boolean hasReports, String search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (courseId != null) {
                predicates.add(cb.equal(root.get("course").get("courseID"), courseId));
            }

            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("userID"), userId));
            }

            if (rating != null) {
                predicates.add(cb.equal(root.get("rating"), rating));
            }

            if (hasReports != null) {
                // Placeholder: Feedback entity currently doesn't track reports separately
            }

            if (search != null && !search.trim().isEmpty()) {
                String likePattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("content")), likePattern),
                        cb.like(cb.lower(root.get("course").get("title")), likePattern),
                        cb.like(cb.lower(root.get("user").get("fullName")), likePattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Get feedback statistics for admin dashboard
     */
    public FeedbackStatisticsDTO getFeedbackStatistics() {
        long totalFeedbacks = feedbackRepository.count();
        Double avgRating = feedbackRepository.findAll().stream()
                .mapToInt(Feedback::getRating)
                .average()
                .orElse(0.0);

        // Calculate rating distribution
        int[] distribution = new int[5];
        List<Feedback> allFeedback = feedbackRepository.findAll();
        for (Feedback feedback : allFeedback) {
            if (feedback.getRating() >= 1 && feedback.getRating() <= 5) {
                distribution[feedback.getRating() - 1]++;
            }
        }

        FeedbackStatisticsDTO stats = new FeedbackStatisticsDTO();
        stats.setTotalFeedbacks(totalFeedbacks);
        stats.setAverageRating(avgRating);
        stats.setRatingDistribution(distribution);
        stats.setReportedFeedbacks(0); // TODO: Implement reported feedback tracking
        stats.setTodaysFeedbacks(0); // TODO: Implement time-based statistics
        stats.setThisWeekFeedbacks(0);
        stats.setThisMonthFeedbacks(0);

        return stats;
    }

    /**
     * Delete feedback for admin (bypasses ownership check)
     */
    @Transactional
    public void deleteFeedbackAdmin(Integer feedbackId) {
        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new IllegalArgumentException("Feedback not found"));

        feedbackRepository.delete(feedback);
    }
}
