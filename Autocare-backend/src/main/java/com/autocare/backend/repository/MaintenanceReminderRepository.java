
package com.autocare.backend.repository;

import com.autocare.backend.entity.MaintenanceReminder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceReminderRepository
        extends JpaRepository<MaintenanceReminder, Long> {

    List<MaintenanceReminder> findByVehicleVehicleId(Long vehicleId);
}
