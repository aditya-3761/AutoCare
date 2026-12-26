
package com.autocare.backend.service;

import com.autocare.backend.entity.Inspection;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.repository.InspectionRepository;
import com.autocare.backend.repository.ServiceRecordRepository;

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
class InspectionServiceTest {

    @Mock
    private InspectionRepository inspectionRepository;

    @Mock
    private ServiceRecordRepository serviceRecordRepository;

    private InspectionService inspectionService;

    private ServiceRecord record;
    private Inspection inspection;

    @BeforeEach
    void setUp() {

        inspectionService = new InspectionService(
                inspectionRepository,
                serviceRecordRepository
        );

        record = new ServiceRecord();
        record.setRecordId(10L);
        record.setStatus("IN_PROGRESS");

        inspection = new Inspection();
        inspection.setInspectionId(1L);
        inspection.setServiceRecord(record);
        inspection.setVehicleCondition("Good");
        inspection.setProblemsFound("Minor scratches");
        inspection.setRecommendedRepairs("Polishing");
        inspection.setInspectionStatus("PENDING");
    }

    // ================= CREATE INSPECTION =================

    @Test
    void createInspectionShouldSaveValidInspection() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(record));

        when(inspectionRepository.save(any(Inspection.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Inspection result = inspectionService.createInspection(
                10L, inspection
        );

        assertNotNull(result);
        assertSame(record, result.getServiceRecord());
        assertEquals("Good", result.getVehicleCondition());
        assertEquals("PENDING", result.getInspectionStatus());

        verify(inspectionRepository).save(inspection);
    }

    @Test
    void createInspectionShouldResetGeneratedAndDateFields() {

        inspection.setInspectionId(99L);

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(record));

        when(inspectionRepository.save(any(Inspection.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Inspection result = inspectionService.createInspection(
                10L, inspection
        );

        assertNull(result.getInspectionId());
        assertNull(result.getInspectionDate());
        assertNull(result.getCreatedAt());
        assertEquals("PENDING", result.getInspectionStatus());
    }

    @Test
    void createInspectionShouldRejectNullInspection() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.createInspection(10L, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(serviceRecordRepository);
        verify(inspectionRepository, never()).save(any());
    }

    @Test
    void createInspectionShouldRejectMissingVehicleCondition() {

        inspection.setVehicleCondition(" ");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.createInspection(10L, inspection)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(serviceRecordRepository);
    }

    @Test
    void createInspectionShouldRejectUnknownServiceRecord() {

        when(serviceRecordRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.createInspection(99L, inspection)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createInspectionShouldRejectCompletedServiceRecord() {

        record.setStatus("COMPLETED");

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(record));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.createInspection(10L, inspection)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(inspectionRepository, never()).save(any());
    }

    // ================= RETRIEVE INSPECTIONS =================

    @Test
    void getAllInspectionsShouldReturnAllInspections() {

        when(inspectionRepository.findAll())
                .thenReturn(List.of(inspection));

        List<Inspection> result = inspectionService.getAllInspections();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getInspectionId());
    }

    @Test
    void getInspectionByIdShouldReturnInspection() {

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        Inspection result = inspectionService.getInspectionById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getInspectionId());
    }

    @Test
    void getInspectionByIdShouldRejectUnknownInspection() {

        when(inspectionRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.getInspectionById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getInspectionsByRecordIdShouldReturnMatchingInspections() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(record));

        when(inspectionRepository.findByServiceRecordRecordId(10L))
                .thenReturn(List.of(inspection));

        List<Inspection> result =
                inspectionService.getInspectionsByRecordId(10L);

        assertEquals(1, result.size());
        assertSame(inspection, result.get(0));
    }

    @Test
    void getInspectionsByRecordIdShouldRejectUnknownRecord() {

        when(serviceRecordRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.getInspectionsByRecordId(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= UPDATE INSPECTION =================

    @Test
    void updateInspectionShouldUpdateValidDetails() {

        Inspection updated = new Inspection();
        updated.setVehicleCondition("Excellent");
        updated.setProblemsFound("No issues");
        updated.setRecommendedRepairs("None");
        updated.setInspectionStatus("COMPLETED");

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        when(inspectionRepository.save(any(Inspection.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Inspection result =
                inspectionService.updateInspection(1L, updated);

        assertEquals("Excellent", result.getVehicleCondition());
        assertEquals("No issues", result.getProblemsFound());
        assertEquals("None", result.getRecommendedRepairs());
        assertEquals("COMPLETED", result.getInspectionStatus());

        verify(inspectionRepository).save(inspection);
    }

    @Test
    void updateInspectionShouldRejectNullDetails() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.updateInspection(1L, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(inspectionRepository);
    }

    @Test
    void updateInspectionShouldRejectUnknownInspection() {

        when(inspectionRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.updateInspection(99L, inspection)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateInspectionShouldRejectCompletedServiceRecord() {

        record.setStatus("COMPLETED");

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.updateInspection(1L, inspection)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(inspectionRepository, never()).save(any());
    }

    @Test
    void updateInspectionShouldRejectMissingVehicleCondition() {

        Inspection updated = new Inspection();
        updated.setVehicleCondition(" ");

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.updateInspection(1L, updated)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateInspectionShouldRejectUnsupportedStatus() {

        Inspection updated = new Inspection();
        updated.setVehicleCondition("Good");
        updated.setInspectionStatus("CANCELLED");

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> inspectionService.updateInspection(1L, updated)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateInspectionShouldPreserveStatusWhenStatusIsNull() {

        Inspection updated = new Inspection();
        updated.setVehicleCondition("Good");
        updated.setProblemsFound("No issues");
        updated.setRecommendedRepairs("None");
        updated.setInspectionStatus(null);

        when(inspectionRepository.findById(1L))
                .thenReturn(Optional.of(inspection));

        when(inspectionRepository.save(any(Inspection.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Inspection result =
                inspectionService.updateInspection(1L, updated);

        assertEquals("PENDING", result.getInspectionStatus());
    }
}
