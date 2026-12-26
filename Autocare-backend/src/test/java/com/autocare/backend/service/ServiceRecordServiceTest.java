package com.autocare.backend.service;

import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.repository.AdditionalWorkRequestRepository;
import com.autocare.backend.repository.AppointmentRepository;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.autocare.backend.entity.Appointment;
import com.autocare.backend.entity.Mechanic;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceRecordServiceTest {

    @Mock private ServiceRecordRepository serviceRecordRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private MechanicRepository mechanicRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private InvoiceService invoiceService;
    @Mock private AdditionalWorkRequestRepository additionalWorkRepository;

    @InjectMocks private ServiceRecordService serviceRecordService;

    private ServiceRecord record;

    @BeforeEach
    void setUp() {
        record = new ServiceRecord();
        record.setRecordId(1L);
        record.setStatus("PENDING");
    }

    @Test
    void getAllServiceRecordsShouldReturnAllRecords() {
        when(serviceRecordRepository.findAll()).thenReturn(List.of(record));
        assertEquals(1, serviceRecordService.getAllServiceRecords().size());
        verify(serviceRecordRepository).findAll();
    }

    @Test
    void getServiceRecordByIdShouldReturnRecord() {
        when(serviceRecordRepository.findById(1L)).thenReturn(Optional.of(record));
        assertSame(record, serviceRecordService.getServiceRecordById(1L));
    }

    @Test
    void getServiceRecordByIdShouldThrowWhenMissing() {
        when(serviceRecordRepository.findById(99L)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> serviceRecordService.getServiceRecordById(99L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getRecordsByStatusShouldTrimAndUppercaseStatus() {
        when(serviceRecordRepository.findByStatus("IN_PROGRESS")).thenReturn(List.of(record));
        assertEquals(1, serviceRecordService.getRecordsByStatus(" in_progress ").size());
        verify(serviceRecordRepository).findByStatus("IN_PROGRESS");
    }

    @Test
    void getRecordsByStatusShouldRejectBlankStatus() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> serviceRecordService.getRecordsByStatus("  "));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createServiceRecordShouldRejectNullRecord() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> serviceRecordService.createServiceRecord(null));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createServiceRecordShouldRequireAppointmentId() {
        ServiceRecord invalid = new ServiceRecord();
        invalid.setAppointment(new Appointment());
        invalid.setMechanic(new Mechanic());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> serviceRecordService.createServiceRecord(invalid));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createServiceRecordShouldRequireMechanicId() {
        ServiceRecord invalid = new ServiceRecord();
        Appointment appointment = new Appointment();
        appointment.setAppointmentId(1L);
        invalid.setAppointment(appointment);
        invalid.setMechanic(new Mechanic());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> serviceRecordService.createServiceRecord(invalid));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
