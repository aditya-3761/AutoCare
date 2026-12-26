
package com.autocare.backend.repository;

import com.autocare.backend.entity.Invoice;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByServiceRecordRecordId(Long recordId);

    Optional<Invoice> findByServiceRecordRecordId(Long recordId);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByServiceRecordAppointmentCustomerEmailIgnoreCase(
            String email
    );

    List<Invoice> findByStatusIgnoreCase(String status);

    // Lock invoice during payment processing.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.invoiceId = :invoiceId")
    Optional<Invoice> findByIdForUpdate(
            @Param("invoiceId") Long invoiceId
    );
}
