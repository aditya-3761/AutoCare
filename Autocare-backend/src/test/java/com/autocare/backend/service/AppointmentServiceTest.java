package com.autocare.backend.service;

import com.autocare.backend.entity.Appointment;
import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.Service;
import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.repository.AppointmentRepository;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.ServiceRepository;
import com.autocare.backend.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private ServiceRepository serviceRepository;
    @Mock private MechanicRepository mechanicRepository;

    @InjectMocks private AppointmentService appointmentService;

    private Customer customer;
    private Vehicle vehicle;
    private Service selectedService;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setEmail("customer@example.com");

        vehicle = new Vehicle();
        vehicle.setVehicleId(10L);
        vehicle.setCustomer(customer);

        selectedService = new Service();
        selectedService.setServiceId(20L);
        selectedService.setActive(true);
    }

    @Test
    void createAppointmentShouldSaveAsRequested() {
        Appointment request = validAppointment();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(serviceRepository.findById(20L)).thenReturn(Optional.of(selectedService));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.createAppointment(request);

        assertEquals("REQUESTED", result.getStatus());
        assertSame(customer, result.getCustomer());
        assertSame(vehicle, result.getVehicle());
        assertSame(selectedService, result.getService());
        assertNull(result.getMechanic());
        verify(appointmentRepository).save(request);
    }

    @Test
    void createAppointmentShouldRejectMissingRequiredRelations() {
        Appointment request = new Appointment();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> appointmentService.createAppointment(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(customerRepository, vehicleRepository, serviceRepository,
                appointmentRepository);
    }

    @Test
    void createAppointmentShouldRejectPastDate() {
        Appointment request = validAppointment();
        request.setAppointmentDate(LocalDate.now().minusDays(1));
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(serviceRepository.findById(20L)).thenReturn(Optional.of(selectedService));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> appointmentService.createAppointment(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void createAppointmentShouldRejectVehicleOwnedByAnotherCustomer() {
        Appointment request = validAppointment();
        Customer differentCustomer = new Customer();
        differentCustomer.setCustomerId(99L);
        vehicle.setCustomer(differentCustomer);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> appointmentService.createAppointment(request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(serviceRepository);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void updateAppointmentStatusShouldConfirmRequestedAppointment() {
        Appointment appointment = new Appointment();
        appointment.setStatus("REQUESTED");
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(appointment)).thenReturn(appointment);

        Appointment result = appointmentService.updateAppointmentStatus(5L, " confirmed ");

        assertEquals("CONFIRMED", result.getStatus());
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void updateAppointmentStatusShouldRejectInvalidTransition() {
        Appointment appointment = new Appointment();
        appointment.setStatus("CONFIRMED");
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(appointment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> appointmentService.updateAppointmentStatus(5L, "REJECTED"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void getMyAppointmentsShouldReturnAppointmentsForLoggedInCustomer() {
        when(customerRepository.findByEmailIgnoreCase("customer@example.com"))
                .thenReturn(Optional.of(customer));
        List<Appointment> expected = List.of(new Appointment(), new Appointment());
        when(appointmentRepository.findByCustomerCustomerId(1L)).thenReturn(expected);

        List<Appointment> result = appointmentService.getMyAppointments("customer@example.com");

        assertEquals(2, result.size());
        assertSame(expected, result);
        verify(appointmentRepository).findByCustomerCustomerId(1L);
    }

    private Appointment validAppointment() {
        Appointment appointment = new Appointment();
        appointment.setCustomer(customer);
        appointment.setVehicle(vehicle);
        appointment.setService(selectedService);
        appointment.setAppointmentDate(LocalDate.now().plusDays(1));
        appointment.setAppointmentTime(LocalTime.of(10, 0));
        appointment.setProblemDescription("Routine maintenance");
        return appointment;
    }
}
