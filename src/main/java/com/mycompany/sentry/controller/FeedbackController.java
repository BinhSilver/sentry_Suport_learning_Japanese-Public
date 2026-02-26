package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.*;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    // Create or update feedback
    @PostMapping
    public ResponseEntity<ApiResponse<FeedbackResponse>> createOrUpdateFeedback(
            @Valid @RequestBody CreateFeedbackRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            FeedbackResponse response = feedbackService.createOrUpdateFeedback(userDetails.getUser(), request);
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedback submitted successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Get feedback for a course
    @GetMapping("/course/{courseId}")
    public ResponseEntity<ApiResponse<FeedbackListResponse>> getCourseFeedbacks(
            @PathVariable Integer courseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Integer currentUserId = userDetails != null ? userDetails.getUser().getUserID() : null;

        try {
            FeedbackListResponse response = feedbackService.getCourseFeedbacks(courseId, page, size, currentUserId);
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedbacks retrieved successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Get feedback summary for a course
    @GetMapping("/course/{courseId}/summary")
    public ResponseEntity<ApiResponse<FeedbackSummaryResponse>> getCourseFeedbackSummary(
            @PathVariable Integer courseId) {

        try {
            FeedbackSummaryResponse response = feedbackService.getCourseFeedbackSummary(courseId);
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedback summary retrieved successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Get user's feedback for a course
    @GetMapping("/course/{courseId}/my-feedback")
    public ResponseEntity<ApiResponse<FeedbackResponse>> getUserFeedbackForCourse(
            @PathVariable Integer courseId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            var feedback = feedbackService.getUserFeedbackForCourse(courseId, userDetails.getUser());
            if (feedback.isPresent()) {
                return ResponseEntity.ok(new ApiResponse<>(true, "User feedback retrieved successfully", feedback.get()));
            } else {
                return ResponseEntity.ok(new ApiResponse<>(true, "No feedback found", null));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Get feedback for editing
    @GetMapping("/{feedbackId}/edit")
    public ResponseEntity<ApiResponse<FeedbackResponse>> getFeedbackForEditing(
            @PathVariable Integer feedbackId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            var feedback = feedbackService.getFeedbackForEditing(feedbackId, userDetails.getUser());
            if (feedback.isPresent()) {
                return ResponseEntity.ok(new ApiResponse<>(true, "Feedback retrieved for editing", feedback.get()));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Update feedback content
    @PutMapping("/{feedbackId}")
    public ResponseEntity<ApiResponse<FeedbackResponse>> updateFeedback(
            @PathVariable Integer feedbackId,
            @Valid @RequestBody CreateFeedbackRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            FeedbackResponse response = feedbackService.updateFeedbackContent(feedbackId, userDetails.getUser(), request);
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedback updated successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Delete feedback
    @DeleteMapping("/{feedbackId}")
    public ResponseEntity<ApiResponse<Void>> deleteFeedback(
            @PathVariable Integer feedbackId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            feedbackService.deleteFeedback(feedbackId, userDetails.getUser());
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedback deleted successfully", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Vote on feedback (like/dislike)
    @PostMapping("/{feedbackId}/vote")
    public ResponseEntity<ApiResponse<FeedbackResponse>> voteOnFeedback(
            @PathVariable Integer feedbackId,
            @Valid @RequestBody VoteRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            FeedbackResponse response = feedbackService.voteOnFeedback(feedbackId, userDetails.getUser(), request);
            return ResponseEntity.ok(new ApiResponse<>(true, "Vote recorded successfully", response));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }

    // Report inappropriate feedback
    @PostMapping("/{feedbackId}/report")
    public ResponseEntity<ApiResponse<Void>> reportFeedback(
            @PathVariable Integer feedbackId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, "User must be logged in", null));
        }

        try {
            feedbackService.reportFeedback(feedbackId, userDetails.getUser());
            return ResponseEntity.ok(new ApiResponse<>(true, "Feedback reported successfully", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                new ApiResponse<>(false, e.getMessage(), null));
        }
    }
}
