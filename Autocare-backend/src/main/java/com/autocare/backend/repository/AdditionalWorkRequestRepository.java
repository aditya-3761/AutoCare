package com.autocare.backend.repository;

import com.autocare.backend.entity.AdditionalWorkRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdditionalWorkRequestRepository
        extends JpaRepository<AdditionalWorkRequest, Long> {

    List<AdditionalWorkRequest> findByServiceRecordRecordId(Long recordId);

    List<AdditionalWorkRequest> findByServiceRecordMechanicMechanicId(Long mechanicId);

    List<AdditionalWorkRequest>
    findByServiceRecordAppointmentCustomerEmailIgnoreCase(String email);

    boolean existsByServiceRecordRecordIdAndStatusIn(
            Long recordId, List<String> statuses);
}
