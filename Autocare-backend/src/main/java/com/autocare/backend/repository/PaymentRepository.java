
package com.autocare.backend.repository;

import com.autocare.backend.entity.Payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByInvoiceInvoiceId(Long invoiceId);

    List<Payment> findByInvoiceInvoiceIdAndStatusIgnoreCase(
            Long invoiceId,
            String status
    );

    // Total successful collections.
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
            "WHERE UPPER(p.status) = UPPER(:status)")
    BigDecimal sumAmountByStatus(@Param("status") String status);

    // Total successful payments for one invoice.
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
            "WHERE p.invoice.invoiceId = :invoiceId " +
            "AND UPPER(p.status) = 'SUCCESS'")
    BigDecimal sumSuccessfulPaymentsByInvoice(
            @Param("invoiceId") Long invoiceId
    );

    // Latest 20 successful payments.
    List<Payment> findTop20ByStatusIgnoreCaseOrderByPaymentDateDesc(
            String status
    );
}
