
package com.autocare.backend.service;

import com.autocare.backend.entity.*;
import com.autocare.backend.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private ServiceRecordRepository serviceRecordRepository;

    private FeedbackService feedbackService;

    private ServiceRecord completedRecord;
    private Feedback feedback;

    @BeforeEach
    void setUp() {

        feedbackService = new FeedbackService(
                feedbackRepository,
                serviceRecordRepository
        );

        Customer customer = new Customer();
        customer.setEmail("owner@example.com");

        Appointment appointment = new Appointment();
        appointment.setCustomer(customer);

        completedRecord = new ServiceRecord();
        completedRecord.setRecordId(10L);
        completedRecord.setStatus("COMPLETED");
        completedRecord.setAppointment(appointment);

        feedback = new Feedback();
        feedback.setFeedbackId(20L);
        feedback.setRating(5);
        feedback.setComments("Excellent service");
        feedback.setServiceRecord(completedRecord);
    }

    // ================= ADD FEEDBACK TESTS =================

    @Test
    void addFeedbackShouldSaveValidFeedback() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        when(feedbackRepository.save(any(Feedback.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Feedback result = feedbackService.addFeedback(
                10L,
                feedback,
                "owner@example.com"
        );

        assertNotNull(result);
        assertEquals(5, result.getRating());
        assertEquals("Excellent service", result.getComments());
        assertSame(completedRecord, result.getServiceRecord());

        verify(feedbackRepository).save(feedback);
    }

    @Test
    void addFeedbackShouldRejectMissingServiceRecord() {

        when(serviceRecordRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        99L,
                        feedback,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectAnotherCustomersRecord() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        feedback,
                        "other@example.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectIncompleteServiceRecord() {

        completedRecord.setStatus("IN_PROGRESS");

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        feedback,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectDuplicateFeedback() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        feedback,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectNullFeedback() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        null,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectInvalidRating() {

        feedback.setRating(0);

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        feedback,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void addFeedbackShouldRejectRatingAboveFive() {

        feedback.setRating(6);

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.addFeedback(
                        10L,
                        feedback,
                        "owner@example.com"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    // ================= RETRIEVAL TESTS =================

    @Test
    void getAllFeedbackShouldReturnAllFeedback() {

        when(feedbackRepository.findAll())
                .thenReturn(List.of(feedback));

        List<Feedback> result = feedbackService.getAllFeedback();

        assertEquals(1, result.size());
        assertEquals(20L, result.get(0).getFeedbackId());
    }

    @Test
    void getFeedbackByIdShouldReturnFeedback() {

        when(feedbackRepository.findById(20L))
                .thenReturn(Optional.of(feedback));

        Feedback result = feedbackService.getFeedbackById(20L);

        assertNotNull(result);
        assertEquals(20L, result.getFeedbackId());
    }

    @Test
    void getFeedbackByIdShouldRejectUnknownFeedback() {

        when(feedbackRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.getFeedbackById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getFeedbackByRecordIdShouldReturnFeedback() {

        when(feedbackRepository.findByServiceRecordRecordId(10L))
                .thenReturn(Optional.of(feedback));

        Feedback result = feedbackService.getFeedbackByRecordId(10L);

        assertNotNull(result);
        assertEquals(5, result.getRating());
    }

    @Test
    void getFeedbackByRecordIdShouldRejectUnknownFeedback() {

        when(feedbackRepository.findByServiceRecordRecordId(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.getFeedbackByRecordId(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= CUSTOMER OWNERSHIP TESTS =================

    @Test
    void getFeedbackByIdForCustomerShouldRejectAnotherCustomer() {

        when(feedbackRepository.findById(20L))
                .thenReturn(Optional.of(feedback));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.getFeedbackByIdForCustomer(
                        20L,
                        "other@example.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getFeedbackByRecordIdForCustomerShouldReturnOwnFeedback() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(feedbackRepository.findByServiceRecordRecordId(10L))
                .thenReturn(Optional.of(feedback));

        Feedback result = feedbackService.getFeedbackByRecordIdForCustomer(
                10L,
                "owner@example.com"
        );

        assertNotNull(result);
        assertEquals(20L, result.getFeedbackId());
    }

    // ================= RATING TESTS =================

    @Test
    void getFeedbackByRatingShouldRejectInvalidRating() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.getFeedbackByRating(6)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void getFeedbackByRatingShouldReturnMatchingFeedback() {

        when(feedbackRepository.findByRating(5))
                .thenReturn(List.of(feedback));

        List<Feedback> result = feedbackService.getFeedbackByRating(5);

        assertEquals(1, result.size());
        assertEquals(5, result.get(0).getRating());
    }

    // ================= AVERAGE RATING TESTS =================

    @Test
    void getAverageRatingShouldReturnAverage() {

        when(feedbackRepository.getAverageRating())
                .thenReturn(4.5);

        Double result = feedbackService.getAverageRating();

        assertEquals(4.5, result);
    }

    @Test
    void getAverageRatingShouldReturnZeroWhenNoFeedbackExists() {

        when(feedbackRepository.getAverageRating())
                .thenReturn(null);

        Double result = feedbackService.getAverageRating();

        assertEquals(0.0, result);
    }

    // ================= DELETE TEST =================

    @Test
    void deleteFeedbackShouldDeleteExistingFeedback() {

        when(feedbackRepository.findById(20L))
                .thenReturn(Optional.of(feedback));

        feedbackService.deleteFeedback(20L);

        verify(feedbackRepository).delete(feedback);
    }
}
