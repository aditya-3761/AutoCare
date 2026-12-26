
package com.autocare.backend.service;

import com.autocare.backend.dto.VehicleServiceHistoryDTO;
import com.autocare.backend.entity.*;
import com.autocare.backend.repository.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class VehicleServiceHistoryService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    public VehicleServiceHistoryService(
            ServiceRecordRepository serviceRecordRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository) {
        this.serviceRecordRepository = serviceRecordRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
    }

    public List<VehicleServiceHistoryDTO> getHistoryByVehicle(Long vehicleId) {

        List<VehicleServiceHistoryDTO> history = new ArrayList<>();

        List<ServiceRecord> records = serviceRecordRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();
        List<Payment> payments = paymentRepository.findAll();

        for (ServiceRecord record : records) {

            if (record.getAppointment() == null ||
                    record.getAppointment().getVehicle() == null ||
                    !record.getAppointment().getVehicle()
                            .getVehicleId().equals(vehicleId)) {
                continue;
            }

            VehicleServiceHistoryDTO dto = new VehicleServiceHistoryDTO();

            dto.setRecordId(record.getRecordId());
            dto.setRegistrationNumber(
                    record.getAppointment().getVehicle().getRegistrationNumber());

            dto.setServiceName(
                    record.getAppointment().getService().getServiceName());

            dto.setMechanicName(
                    record.getMechanic() != null
                            ? record.getMechanic().getName()
                            : "Not Assigned");

            dto.setStatus(record.getStatus());

            dto.setServiceDate(
                    record.getCompletionDate() != null
                            ? record.getCompletionDate()
                            : record.getStartDate());

            dto.setLaborCost(record.getLaborCost());

            Invoice matchingInvoice = null;

            for (Invoice invoice : invoices) {
                if (invoice.getServiceRecord() != null &&
                        invoice.getServiceRecord().getRecordId()
                                .equals(record.getRecordId())) {
                    matchingInvoice = invoice;
                    break;
                }
            }

            if (matchingInvoice != null) {

                dto.setInvoiceAmount(matchingInvoice.getTotalAmount());

                java.math.BigDecimal paidAmount =
                        java.math.BigDecimal.ZERO;

                for (Payment payment : payments) {
                    if (payment.getInvoice() != null &&
                            payment.getInvoice().getInvoiceId()
                                    .equals(matchingInvoice.getInvoiceId()) &&
                            "SUCCESS".equalsIgnoreCase(payment.getStatus()) &&
                            payment.getAmount() != null) {

                        paidAmount = paidAmount.add(payment.getAmount());
                    }
                }

                if (paidAmount.compareTo(matchingInvoice.getTotalAmount()) >= 0) {
                    dto.setPaymentStatus("PAID");
                } else if (paidAmount.compareTo(java.math.BigDecimal.ZERO) > 0) {
                    dto.setPaymentStatus("PARTIAL");
                } else {
                    dto.setPaymentStatus("UNPAID");
                }

            } else {
                dto.setInvoiceAmount(java.math.BigDecimal.ZERO);
                dto.setPaymentStatus("NOT GENERATED");
            }

            history.add(dto);
        }

        return history;
    }
}
