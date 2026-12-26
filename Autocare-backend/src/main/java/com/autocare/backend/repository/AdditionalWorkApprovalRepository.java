
package com.autocare.backend.repository;

import com.autocare.backend.entity.AdditionalWorkApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdditionalWorkApprovalRepository
        extends JpaRepository<AdditionalWorkApproval, Long> {

    List<AdditionalWorkApproval>
    findByServiceRecordRecordId(Long recordId);

    List<AdditionalWorkApproval> findByStatus(String status);
}
