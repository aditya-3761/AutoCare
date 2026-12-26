
package com.autocare.backend.repository;

import com.autocare.backend.entity.ServiceRecordItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRecordItemRepository
        extends JpaRepository<ServiceRecordItem, Long> {

    List<ServiceRecordItem> findByServiceRecordRecordId(Long recordId);

    boolean existsByServiceRecordRecordId(Long recordId);

    List<ServiceRecordItem> findByItemNameContainingIgnoreCase(String itemName);

    boolean existsByServiceRecordRecordIdAndPartPartId(
            Long recordId, Long partId);
}
