
package com.autocare.backend.repository;

import com.autocare.backend.entity.Inspection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspectionRepository
        extends JpaRepository<Inspection, Long> {

    List<Inspection> findByServiceRecordRecordId(Long recordId);
}
