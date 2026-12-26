
package com.autocare.backend.repository;

import com.autocare.backend.entity.InventoryTransaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction>
    findByPartPartIdOrderByCreatedAtDesc(Long partId);

    List<InventoryTransaction>
    findByTransactionTypeIgnoreCaseOrderByCreatedAtDesc(
            String transactionType
    );

    List<InventoryTransaction>
    findByReferenceTypeAndReferenceId(
            String referenceType,
            Long referenceId
    );

    // Total quantity added or removed.
    @Query("SELECT COALESCE(SUM(t.quantity), 0) " +
            "FROM InventoryTransaction t " +
            "WHERE UPPER(t.transactionType) = UPPER(:type)")
    Long sumQuantityByTransactionType(
            @Param("type") String type
    );

    // Latest inventory transactions first.
    List<InventoryTransaction> findAllByOrderByCreatedAtDesc();
}
