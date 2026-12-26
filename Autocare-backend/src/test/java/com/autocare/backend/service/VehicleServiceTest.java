
package com.autocare.backend.service;

import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.VehicleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerRepository customerRepository;

    private VehicleService vehicleService;

    private Vehicle vehicle;
    private Customer customer;

    @BeforeEach
    void setUp() {

        vehicleService = new VehicleService(
                vehicleRepository,
                customerRepository
        );

        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setName("Test Customer");
        customer.setEmail("owner@example.com");

        vehicle = new Vehicle();
        vehicle.setVehicleId(10L);
        vehicle.setRegistrationNumber("UP14AB1234");
        vehicle.setBrand("Hyundai");
        vehicle.setModel("Creta");
        vehicle.setManufacturingYear(2024);
        vehicle.setFuelType("PETROL");
        vehicle.setColor("White");
        vehicle.setCurrentMileage(15000.0);
        vehicle.setCustomer(customer);
    }

    // ================= CREATE VEHICLE TESTS =================

    @Test
    void createVehicleShouldSaveValidVehicle() {

        when(vehicleRepository.existsByRegistrationNumberIgnoreCase(
                "UP14AB1234")).thenReturn(false);

        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Vehicle result = vehicleService.createVehicle(vehicle);

        assertNotNull(result);
        assertEquals("UP14AB1234", result.getRegistrationNumber());
        assertEquals("Hyundai", result.getBrand());

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void createVehicleShouldNormalizeRegistrationNumber() {

        vehicle.setRegistrationNumber(" up14ab1234 ");

        when(vehicleRepository.existsByRegistrationNumberIgnoreCase(
                "UP14AB1234")).thenReturn(false);

        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Vehicle result = vehicleService.createVehicle(vehicle);

        assertEquals("UP14AB1234", result.getRegistrationNumber());
    }

    @Test
    void createVehicleShouldRejectMissingRegistrationNumber() {

        vehicle.setRegistrationNumber(" ");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.createVehicle(vehicle)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void createVehicleShouldRejectDuplicateRegistrationNumber() {

        when(vehicleRepository.existsByRegistrationNumberIgnoreCase(
                "UP14AB1234")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.createVehicle(vehicle)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    // ================= CUSTOMER CREATE TESTS =================

    @Test
    void createVehicleForCustomerShouldAssignLoggedInCustomer() {

        when(customerRepository.findByEmailIgnoreCase(
                "owner@example.com")).thenReturn(Optional.of(customer));

        when(vehicleRepository.existsByRegistrationNumberIgnoreCase(
                "UP14AB1234")).thenReturn(false);

        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Vehicle result = vehicleService.createVehicleForCustomer(
                vehicle,
                "owner@example.com"
        );

        assertSame(customer, result.getCustomer());

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void createVehicleForCustomerShouldRejectUnknownCustomer() {

        when(customerRepository.findByEmailIgnoreCase(
                "missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.createVehicleForCustomer(
                        vehicle,
                        "missing@example.com"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    // ================= GET VEHICLE TESTS =================

    @Test
    void getAllVehiclesShouldReturnAllVehicles() {

        when(vehicleRepository.findAll())
                .thenReturn(List.of(vehicle));

        List<Vehicle> result = vehicleService.getAllVehicles();

        assertEquals(1, result.size());
        assertEquals("UP14AB1234",
                result.get(0).getRegistrationNumber());
    }

    @Test
    void getVehicleByIdShouldReturnVehicle() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        Vehicle result = vehicleService.getVehicleById(10L);

        assertNotNull(result);
        assertEquals(10L, result.getVehicleId());
    }

    @Test
    void getVehicleByIdShouldRejectUnknownVehicle() {

        when(vehicleRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.getVehicleById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= CUSTOMER OWNERSHIP TESTS =================

    @Test
    void getVehicleByIdForCustomerShouldReturnOwnVehicle() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        Vehicle result = vehicleService.getVehicleByIdForCustomer(
                10L,
                "owner@example.com"
        );

        assertNotNull(result);
        assertEquals("UP14AB1234", result.getRegistrationNumber());
    }

    @Test
    void getVehicleByIdForCustomerShouldRejectAnotherCustomer() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.getVehicleByIdForCustomer(
                        10L,
                        "other@example.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    // ================= UPDATE VEHICLE TESTS =================

    @Test
    void updateVehicleShouldUpdateVehicleDetails() {

        Vehicle updated = new Vehicle();
        updated.setRegistrationNumber("UP14AB1234");
        updated.setBrand("Toyota");
        updated.setModel("Fortuner");
        updated.setManufacturingYear(2025);
        updated.setFuelType("DIESEL");
        updated.setColor("Black");
        updated.setCurrentMileage(20000.0);

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Vehicle result = vehicleService.updateVehicle(10L, updated);

        assertEquals("Toyota", result.getBrand());
        assertEquals("Fortuner", result.getModel());
        assertEquals("Black", result.getColor());
        assertEquals(20000.0, result.getCurrentMileage());
    }

    @Test
    void updateVehicleShouldRejectDuplicateRegistrationNumber() {

        Vehicle updated = new Vehicle();
        updated.setRegistrationNumber("UP14XY9999");

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(vehicleRepository.existsByRegistrationNumberIgnoreCase(
                "UP14XY9999")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.updateVehicle(10L, updated)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void updateVehicleShouldRejectMissingRegistrationNumber() {

        Vehicle updated = new Vehicle();
        updated.setRegistrationNumber("");

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.updateVehicle(10L, updated)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateVehicleForCustomerShouldPreserveOwnership() {

        Vehicle updated = new Vehicle();
        updated.setRegistrationNumber("UP14AB1234");
        updated.setBrand("Honda");
        updated.setModel("City");
        updated.setManufacturingYear(2025);
        updated.setFuelType("PETROL");
        updated.setColor("Silver");
        updated.setCurrentMileage(10000.0);

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(vehicleRepository.save(any(Vehicle.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Vehicle result = vehicleService.updateVehicleForCustomer(
                10L,
                updated,
                "owner@example.com"
        );

        assertEquals("Honda", result.getBrand());
        assertSame(customer, result.getCustomer());
    }

    // ================= DELETE VEHICLE TESTS =================

    @Test
    void deleteVehicleShouldDeleteExistingVehicle() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        vehicleService.deleteVehicle(10L);

        verify(vehicleRepository).delete(vehicle);
    }

    @Test
    void deleteVehicleForCustomerShouldDeleteOwnVehicle() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        vehicleService.deleteVehicleForCustomer(
                10L,
                "owner@example.com"
        );

        verify(vehicleRepository).delete(vehicle);
    }

    @Test
    void deleteVehicleForCustomerShouldRejectAnotherCustomer() {

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.deleteVehicleForCustomer(
                        10L,
                        "other@example.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());

        verify(vehicleRepository, never()).delete(any(Vehicle.class));
    }

    // ================= CUSTOMER VEHICLES TESTS =================

    @Test
    void getMyVehiclesShouldReturnLoggedInCustomersVehicles() {

        when(customerRepository.findByEmailIgnoreCase(
                "owner@example.com")).thenReturn(Optional.of(customer));

        when(vehicleRepository.findByCustomerCustomerId(1L))
                .thenReturn(List.of(vehicle));

        List<Vehicle> result = vehicleService.getMyVehicles(
                "owner@example.com"
        );

        assertEquals(1, result.size());
        assertEquals("UP14AB1234",
                result.get(0).getRegistrationNumber());
    }

    @Test
    void getMyVehiclesShouldRejectUnknownCustomer() {

        when(customerRepository.findByEmailIgnoreCase(
                "missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> vehicleService.getMyVehicles("missing@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
