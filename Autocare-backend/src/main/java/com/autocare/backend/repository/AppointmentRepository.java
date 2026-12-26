
package com.autocare.backend.repository;

import com.autocare.backend.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // Customer appointments
    List<Appointment> findByCustomerCustomerId(Long customerId);

    // Vehicle appointments
    List<Appointment> findByVehicleVehicleId(Long vehicleId);

    // Appointments by status
    List<Appointment> findByStatus(String status);

    // Appointments assigned to a particular mechanic
    List<Appointment> findByMechanicMechanicId(Long mechanicId);

    // Appointments assigned to the logged-in mechanic
    List<Appointment> findByMechanicUserEmailIgnoreCase(String email);
}
