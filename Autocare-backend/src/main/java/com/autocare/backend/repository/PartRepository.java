
package com.autocare.backend.repository;

import com.autocare.backend.entity.Part;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PartRepository extends JpaRepository<Part, Long> {

    boolean existsByPartNameIgnoreCase(String partName);

    List<Part> findByCategoryIgnoreCase(String category);

    List<Part> findByActive(boolean active);

    List<Part> findByQuantityInStockLessThanEqual(Integer quantity);

    List<Part> findByPartNameContainingIgnoreCase(String partName);

    // Lock a part during stock modification.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Part p WHERE p.partId = :partId")
    Optional<Part> findByIdForUpdate(
            @Param("partId") Long partId
    );

    // Active parts at or below their individual reorder level.
    @Query("SELECT p FROM Part p WHERE p.active = true " +
            "AND p.quantityInStock <= p.reorderLevel " +
            "ORDER BY p.quantityInStock ASC")
    List<Part> findLowStockParts();

    // Active parts with no stock.
    @Query("SELECT p FROM Part p WHERE p.active = true " +
            "AND p.quantityInStock <= 0")
    List<Part> findOutOfStockParts();
}
