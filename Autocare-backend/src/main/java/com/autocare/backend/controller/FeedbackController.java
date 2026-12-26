
package com.autocare.backend.controller;

import com.autocare.backend.entity.Feedback;
import com.autocare.backend.service.FeedbackService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    // Submit feedback for own service record
    @PostMapping("/record/{recordId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Feedback addFeedback(
            @PathVariable Long recordId,
            @RequestBody Feedback feedback,
            Authentication authentication) {

        return feedbackService.addFeedback(
                recordId, feedback, authentication.getName());
    }

    // Get all feedback - ADMIN
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Feedback> getAllFeedback() {
        return feedbackService.getAllFeedback();
    }

    // Get feedback by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Feedback getFeedbackById(
            @PathVariable Long id,
            Authentication authentication) {

        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return feedbackService.getFeedbackById(id);
        }

        return feedbackService.getFeedbackByIdForCustomer(
                id, authentication.getName());
    }

    // Get feedback by service record
    @GetMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Feedback getFeedbackByRecordId(
            @PathVariable Long recordId,
            Authentication authentication) {

        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return feedbackService.getFeedbackByRecordId(recordId);
        }

        return feedbackService.getFeedbackByRecordIdForCustomer(
                recordId, authentication.getName());
    }

    // Filter feedback by rating - ADMIN
    @GetMapping("/rating/{rating}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Feedback> getFeedbackByRating(
            @PathVariable Integer rating) {

        return feedbackService.getFeedbackByRating(rating);
    }

    // Get average rating
    @GetMapping("/average-rating")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Double getAverageRating() {
        return feedbackService.getAverageRating();
    }

    // Delete feedback - ADMIN
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteFeedback(@PathVariable Long id) {

        feedbackService.deleteFeedback(id);

        return "Feedback deleted successfully";
    }
}
