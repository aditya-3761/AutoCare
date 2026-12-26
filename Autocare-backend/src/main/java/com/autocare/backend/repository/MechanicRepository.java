
package com.autocare.backend.repository;

import com.autocare.backend.entity.Mechanic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MechanicRepository extends JpaRepository<Mechanic, Long> {

    Optional<Mechanic> findByUserEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    List<Mechanic> findByAvailable(boolean available);

    List<Mechanic> findBySpecializationIgnoreCase(String specialization);

    List<Mechanic> findByActive(boolean active);

    List<Mechanic> findByActiveAndAvailable(boolean active, boolean available);
}
