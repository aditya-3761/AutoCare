
package com.autocare.backend.service;

import com.autocare.backend.entity.Service;
import com.autocare.backend.repository.ServiceRepository;

import java.util.List;

@org.springframework.stereotype.Service
public class ServiceCatalogService {

    private final ServiceRepository serviceRepository;

    public ServiceCatalogService(ServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    // ADMIN: CREATE SERVICE
    public Service createService(Service service) {
        return serviceRepository.save(service);
    }

    // ADMIN: GET ALL SERVICES
    public List<Service> getAllServices() {
        return serviceRepository.findAll();
    }

    // CUSTOMER: GET ACTIVE SERVICES
    public List<Service> getActiveServices() {
        return serviceRepository.findByActiveTrue();
    }

    // ADMIN: GET SERVICE BY ID
    public Service getServiceById(Long id) {
        return serviceRepository.findById(id).orElse(null);
    }

    // CUSTOMER: GET ACTIVE SERVICE BY ID
    public Service getActiveServiceById(Long id) {
        return serviceRepository.findById(id)
                .filter(service -> Boolean.TRUE.equals(service.getActive()))
                .orElseThrow(() ->
                        new RuntimeException("Active service not found"));
    }

    // ADMIN: UPDATE SERVICE
    public Service updateService(Long id, Service service) {

        Service existingService =
                serviceRepository.findById(id).orElse(null);

        if (existingService == null) {
            return null;
        }

        existingService.setServiceName(service.getServiceName());
        existingService.setDescription(service.getDescription());
        existingService.setEstimatedCost(service.getEstimatedCost());
        existingService.setEstimatedDurationMinutes(
                service.getEstimatedDurationMinutes());
        existingService.setActive(service.getActive());

        return serviceRepository.save(existingService);
    }

    // ADMIN: DELETE SERVICE
    public void deleteService(Long id) {
        serviceRepository.deleteById(id);
    }
}
