
package com.autocare.backend.service;

import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.entity.Customer;
import com.autocare.backend.repository.VehicleRepository;
import com.autocare.backend.repository.CustomerRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;

    public VehicleService(
            VehicleRepository vehicleRepository,
            CustomerRepository customerRepository) {

        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
    }

    // CREATE VEHICLE - ADMIN

    @Transactional
    public Vehicle createVehicle(Vehicle vehicle) {

        validateRegistrationNumber(vehicle);

        String registrationNumber =
                vehicle.getRegistrationNumber().trim().toUpperCase();

        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(
                registrationNumber)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vehicle with this registration number already exists"
            );
        }

        vehicle.setRegistrationNumber(registrationNumber);

        return vehicleRepository.save(vehicle);
    }

    // CREATE VEHICLE - CUSTOMER

    @Transactional
    public Vehicle createVehicleForCustomer(
            Vehicle vehicle, String email) {

        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        // Always use the authenticated customer's profile.
        // Ignore any customer ID supplied in the request.
        vehicle.setCustomer(customer);

        return createVehicle(vehicle);
    }

    // GET ALL VEHICLES - ADMIN

    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    // GET VEHICLE BY ID - ADMIN

    public Vehicle getVehicleById(Long id) {

        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vehicle not found"
                ));
    }

    // GET VEHICLE BY ID - CUSTOMER

    public Vehicle getVehicleByIdForCustomer(
            Long id, String email) {

        Vehicle vehicle = getVehicleById(id);

        if (vehicle.getCustomer() == null ||
                vehicle.getCustomer().getEmail() == null ||
                !vehicle.getCustomer().getEmail()
                        .equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another customer's vehicle"
            );
        }

        return vehicle;
    }

    // UPDATE VEHICLE - ADMIN

    @Transactional
    public Vehicle updateVehicle(Long id, Vehicle vehicle) {

        Vehicle existingVehicle = getVehicleById(id);

        updateVehicleDetails(existingVehicle, vehicle);

        return vehicleRepository.save(existingVehicle);
    }

    // UPDATE VEHICLE - CUSTOMER

    @Transactional
    public Vehicle updateVehicleForCustomer(
            Long id, Vehicle vehicle, String email) {

        Vehicle existingVehicle =
                getVehicleByIdForCustomer(id, email);

        // Customer ownership is never changed here.
        updateVehicleDetails(existingVehicle, vehicle);

        return vehicleRepository.save(existingVehicle);
    }

    // COMMON VEHICLE VALIDATION

    private void validateRegistrationNumber(Vehicle vehicle) {

        if (vehicle.getRegistrationNumber() == null ||
                vehicle.getRegistrationNumber().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Registration number is required"
            );
        }
    }

    // COMMON VEHICLE UPDATE

    private void updateVehicleDetails(
            Vehicle existingVehicle, Vehicle vehicle) {

        validateRegistrationNumber(vehicle);

        String newRegistration =
                vehicle.getRegistrationNumber().trim().toUpperCase();

        boolean registrationChanged =
                !existingVehicle.getRegistrationNumber()
                        .equalsIgnoreCase(newRegistration);

        if (registrationChanged &&
                vehicleRepository.existsByRegistrationNumberIgnoreCase(
                        newRegistration)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration number already exists"
            );
        }

        existingVehicle.setRegistrationNumber(newRegistration);
        existingVehicle.setBrand(vehicle.getBrand());
        existingVehicle.setModel(vehicle.getModel());
        existingVehicle.setManufacturingYear(
                vehicle.getManufacturingYear());
        existingVehicle.setFuelType(vehicle.getFuelType());
        existingVehicle.setColor(vehicle.getColor());
        existingVehicle.setCurrentMileage(
                vehicle.getCurrentMileage());
    }

    // DELETE VEHICLE - ADMIN

    @Transactional
    public void deleteVehicle(Long id) {

        Vehicle vehicle = getVehicleById(id);

        vehicleRepository.delete(vehicle);
    }

    // DELETE VEHICLE - CUSTOMER

    @Transactional
    public void deleteVehicleForCustomer(
            Long id, String email) {

        Vehicle vehicle = getVehicleByIdForCustomer(id, email);

        vehicleRepository.delete(vehicle);
    }

    // GET LOGGED-IN CUSTOMER'S VEHICLES

    public List<Vehicle> getMyVehicles(String email) {

        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        return vehicleRepository.findByCustomerCustomerId(
                customer.getCustomerId()
        );
    }
}
