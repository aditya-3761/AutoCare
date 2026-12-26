
package com.autocare.backend.repository;

import com.autocare.backend.entity.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRecordRepository
        extends JpaRepository<ServiceRecord, Long> {

    // Find records by status
    List<ServiceRecord> findByStatus(String status);

    // Find records assigned to a mechanic
    List<ServiceRecord> findByMechanicMechanicId(Long mechanicId);

    // Find records by appointment
    List<ServiceRecord> findByAppointmentAppointmentId(Long appointmentId);

    // Find records belonging to a customer
    List<ServiceRecord> findByAppointmentCustomerCustomerId(Long customerId);

    // Check whether a record already exists for an appointment
    boolean existsByAppointmentAppointmentId(Long appointmentId);
}
