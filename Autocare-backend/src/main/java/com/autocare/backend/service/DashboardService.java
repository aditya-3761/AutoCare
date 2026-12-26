
package com.autocare.backend.service;

import com.autocare.backend.dto.dashboard.*;
import com.autocare.backend.entity.Appointment;
import com.autocare.backend.entity.Invoice;
import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.entity.Payment;
import com.autocare.backend.repository.*;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DashboardService {

    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final AppointmentRepository appointmentRepository;
    private final MechanicRepository mechanicRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final PartRepository partRepository;
    private final FeedbackRepository feedbackRepository;

    public DashboardService(
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            AppointmentRepository appointmentRepository,
            MechanicRepository mechanicRepository,
            ServiceRecordRepository serviceRecordRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PartRepository partRepository,
            FeedbackRepository feedbackRepository) {

        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.appointmentRepository = appointmentRepository;
        this.mechanicRepository = mechanicRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.partRepository = partRepository;
        this.feedbackRepository = feedbackRepository;
    }

    // 1. Overall dashboard
    public DashboardSummary getDashboardSummary() {

        DashboardSummary summary = new DashboardSummary();

        summary.setTotalCustomers(customerRepository.count());
        summary.setTotalVehicles(vehicleRepository.count());
        summary.setTotalAppointments(appointmentRepository.count());
        summary.setTotalMechanics(mechanicRepository.count());
        summary.setTotalServiceRecords(serviceRecordRepository.count());
        summary.setTotalInvoices(invoiceRepository.count());
        summary.setTotalPayments(paymentRepository.count());
        summary.setTotalParts(partRepository.count());
        summary.setTotalFeedback(feedbackRepository.count());

        return summary;
    }

    // 2. Appointment statistics
    public AppointmentStatistics getAppointmentStatistics() {

        List<Appointment> appointments = appointmentRepository.findAll();

        AppointmentStatistics stats = new AppointmentStatistics();

        stats.setTotalAppointments(appointments.size());

        for (Appointment appointment : appointments) {

            String status = appointment.getStatus();

            if (status == null) continue;

            switch (status.toUpperCase()) {
                case "REQUESTED" ->
                        stats.setRequested(stats.getRequested() + 1);
                case "CONFIRMED" ->
                        stats.setConfirmed(stats.getConfirmed() + 1);
                case "REJECTED" ->
                        stats.setRejected(stats.getRejected() + 1);
                case "CANCELLED" ->
                        stats.setCancelled(stats.getCancelled() + 1);
            }
        }

        return stats;
    }

    // 3. Revenue statistics
    public RevenueStatistics getRevenueStatistics() {

        List<Invoice> invoices = invoiceRepository.findAll();
        List<Payment> payments = paymentRepository.findAll();

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;

        for (Payment payment : payments) {

            if (payment.getStatus() != null &&
                    payment.getStatus().equalsIgnoreCase("SUCCESS") &&
                    payment.getAmount() != null) {

                totalRevenue = totalRevenue.add(payment.getAmount());
            }
        }

        for (Invoice invoice : invoices) {

            if (invoice.getTotalAmount() == null) {
                continue;
            }

            BigDecimal paidAmount = BigDecimal.ZERO;

            for (Payment payment : payments) {

                if (payment.getInvoice() != null &&
                        payment.getInvoice().getInvoiceId() != null &&
                        payment.getInvoice().getInvoiceId()
                                .equals(invoice.getInvoiceId()) &&
                        payment.getStatus() != null &&
                        payment.getStatus().equalsIgnoreCase("SUCCESS") &&
                        payment.getAmount() != null) {

                    paidAmount = paidAmount.add(payment.getAmount());
                }
            }

            BigDecimal balance = invoice.getTotalAmount()
                    .subtract(paidAmount);

            if (balance.compareTo(BigDecimal.ZERO) > 0) {
                pendingAmount = pendingAmount.add(balance);
            }
        }

        RevenueStatistics stats = new RevenueStatistics();

        stats.setTotalInvoices(invoices.size());
        stats.setTotalPayments(payments.size());
        stats.setTotalRevenue(totalRevenue);
        stats.setPendingAmount(pendingAmount);

        return stats;
    }

    // 4. Mechanic statistics
    public MechanicStatistics getMechanicStatistics() {

        List<Mechanic> mechanics = mechanicRepository.findAll();

        MechanicStatistics stats = new MechanicStatistics();

        stats.setTotalMechanics(mechanics.size());

        for (Mechanic mechanic : mechanics) {

            if (mechanic.isAvailable()) {
                stats.setAvailableMechanics(
                        stats.getAvailableMechanics() + 1);
            } else {
                stats.setUnavailableMechanics(
                        stats.getUnavailableMechanics() + 1);
            }
        }

        return stats;
    }

    // 5. Inventory statistics
    public long getTotalParts() {
        return partRepository.count();
    }

    public long getLowStockCount() {

        return partRepository.findAll().stream()
                .filter(part -> part.getQuantityInStock()
                        <= part.getReorderLevel())
                .count();
    }

    // 6. Feedback statistics
    public Double getAverageFeedbackRating() {

        Double average = feedbackRepository.getAverageRating();

        return average == null ? 0.0 : average;
    }

    public long getTotalFeedback() {
        return feedbackRepository.count();
    }
}
