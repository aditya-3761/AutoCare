
package com.autocare.backend.service;

import com.autocare.backend.entity.Feedback;
import com.autocare.backend.entity.ServiceRecord;

import com.autocare.backend.repository.FeedbackRepository;
import com.autocare.backend.repository.ServiceRecordRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ServiceRecordRepository serviceRecordRepository;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            ServiceRecordRepository serviceRecordRepository) {

        this.feedbackRepository = feedbackRepository;
        this.serviceRecordRepository = serviceRecordRepository;
    }

    // Verify that service record belongs to logged-in customer
    private void validateCustomerOwnership(
            ServiceRecord record, String email) {

        if (record.getAppointment() == null ||
                record.getAppointment().getCustomer() == null ||
                record.getAppointment().getCustomer().getEmail() == null ||
                email == null ||
                !record.getAppointment().getCustomer().getEmail()
                        .equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this service record");
        }
    }

    // Submit feedback
    @Transactional
    public Feedback addFeedback(
            Long recordId, Feedback feedback, String email) {

        ServiceRecord record = serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));

        validateCustomerOwnership(record, email);

        // Only completed service records can receive feedback
        if (record.getStatus() == null ||
                !record.getStatus().equalsIgnoreCase("COMPLETED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Feedback can only be submitted for completed service records");
        }

        // Prevent duplicate feedback
        if (feedbackRepository.existsByServiceRecordRecordId(recordId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Feedback already exists for this service record");
        }

        // Validate feedback
        if (feedback == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Feedback details are required");
        }

        // Validate rating
        if (feedback.getRating() == null ||
                feedback.getRating() < 1 ||
                feedback.getRating() > 5) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        feedback.setServiceRecord(record);

        return feedbackRepository.save(feedback);
    }

    // Get all feedback - ADMIN
    public List<Feedback> getAllFeedback() {
        return feedbackRepository.findAll();
    }

    // Get feedback by ID - ADMIN
    public Feedback getFeedbackById(Long id) {

        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Feedback not found"));
    }

    // Get feedback by ID - CUSTOMER
    public Feedback getFeedbackByIdForCustomer(
            Long id, String email) {

        Feedback feedback = getFeedbackById(id);

        validateCustomerOwnership(
                feedback.getServiceRecord(), email);

        return feedback;
    }

    // Get feedback by service record - ADMIN
    public Feedback getFeedbackByRecordId(Long recordId) {

        return feedbackRepository.findByServiceRecordRecordId(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Feedback not found for this service record"));
    }

    // Get feedback by service record - CUSTOMER
    public Feedback getFeedbackByRecordIdForCustomer(
            Long recordId, String email) {

        ServiceRecord record = serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));

        validateCustomerOwnership(record, email);

        return getFeedbackByRecordId(recordId);
    }

    // Get feedback by rating
    public List<Feedback> getFeedbackByRating(Integer rating) {

        if (rating == null || rating < 1 || rating > 5) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rating must be between 1 and 5");
        }

        return feedbackRepository.findByRating(rating);
    }

    // Calculate average rating
    public Double getAverageRating() {

        Double average = feedbackRepository.getAverageRating();

        return average == null ? 0.0 : average;
    }

    // Delete feedback (ADMIN only)
    @Transactional
    public void deleteFeedback(Long id) {

        Feedback feedback = getFeedbackById(id);

        feedbackRepository.delete(feedback);
    }
}
