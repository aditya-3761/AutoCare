
package com.autocare.backend.repository;

import com.autocare.backend.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRepository extends JpaRepository<Service, Long> {

    // Fetch only active services
    List<Service> findByActiveTrue();

    // Check whether a service is active
    boolean existsByServiceIdAndActiveTrue(Long serviceId);
}
