
package com.autocare.backend.service;

import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.User;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.UserRepository;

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
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private UserRepository userRepository;

    private CustomerService customerService;

    private Customer customer;
    private User user;

    @BeforeEach
    void setUp() {

        customerService = new CustomerService(
                customerRepository,
                userRepository
        );

        customer = new Customer();
        customer.setCustomerId(1L);
        customer.setName("Test Customer");
        customer.setEmail("owner@example.com");
        customer.setPhone("9876543210");
        customer.setAddress("Delhi");

        user = new User();
        user.setUserId(10L);
        user.setFullName("Test Customer");
        user.setEmail("owner@example.com");
        user.setPassword("encoded-password");
        user.setActive(true);
    }

    // ================= CREATE CUSTOMER =================

    @Test
    void createCustomerShouldSaveValidCustomer() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.empty());

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.createCustomer(customer);

        assertNotNull(result);
        assertEquals("Test Customer", result.getName());
        assertEquals("owner@example.com", result.getEmail());

        verify(customerRepository).save(customer);
    }

    @Test
    void createCustomerShouldRejectDuplicateEmail() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(customer)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(customerRepository, never()).save(any(Customer.class));
    }

    // ================= GET CUSTOMERS =================

    @Test
    void getAllCustomersShouldReturnAllCustomers() {

        when(customerRepository.findAll())
                .thenReturn(List.of(customer));

        List<Customer> result = customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals("Test Customer", result.get(0).getName());
    }

    @Test
    void getAllCustomersShouldReturnEmptyList() {

        when(customerRepository.findAll())
                .thenReturn(List.of());

        List<Customer> result = customerService.getAllCustomers();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getCustomerByIdShouldReturnCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getCustomerById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getCustomerId());
        assertEquals("owner@example.com", result.getEmail());
    }

    @Test
    void getCustomerByIdShouldRejectUnknownCustomer() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.getCustomerById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= UPDATE CUSTOMER =================

    @Test
    void updateCustomerShouldUpdateAllEditableDetails() {

        Customer updated = new Customer();
        updated.setName("Updated Customer");
        updated.setEmail("updated@example.com");
        updated.setPhone("9999999999");
        updated.setAddress("Noida");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.updateCustomer(1L, updated);

        assertEquals("Updated Customer", result.getName());

        // Login email is intentionally not changed by updateCustomer().
        assertEquals("owner@example.com", result.getEmail());

        assertEquals("9999999999", result.getPhone());
        assertEquals("Noida", result.getAddress());

        verify(customerRepository).save(customer);
    }

    @Test
    void updateCustomerShouldRejectUnknownCustomer() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.updateCustomer(99L, customer)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(customerRepository, never()).save(any(Customer.class));
    }

    // ================= DELETE CUSTOMER =================

    @Test
    void deleteCustomerShouldDeleteExistingCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        customerService.deleteCustomer(1L);

        verify(customerRepository).delete(customer);
    }

    @Test
    void deleteCustomerShouldRejectUnknownCustomer() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.deleteCustomer(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(customerRepository, never()).delete(any(Customer.class));
    }

    // ================= GET MY PROFILE =================

    @Test
    void getMyProfileShouldReturnExistingProfile() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getMyProfile(
                "owner@example.com"
        );

        assertNotNull(result);
        assertEquals("owner@example.com", result.getEmail());

        verifyNoInteractions(userRepository);
    }

    @Test
    void getMyProfileShouldNormalizeEmail() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getMyProfile(
                " OWNER@EXAMPLE.COM "
        );

        assertNotNull(result);

        verify(customerRepository).findByEmail("owner@example.com");
    }

    @Test
    void getMyProfileShouldCreateMissingCustomerProfile() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.getMyProfile(
                "owner@example.com"
        );

        assertNotNull(result);
        assertEquals("Test Customer", result.getName());
        assertEquals("owner@example.com", result.getEmail());

        // Profile creation saves the new customer once.
        verify(customerRepository, times(1))
                .save(any(Customer.class));
    }

    @Test
    void getMyProfileShouldRejectUnknownAuthenticatedUser() {

        when(customerRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.getMyProfile("missing@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= UPDATE MY PROFILE =================

    @Test
    void updateMyProfileShouldUpdateNamePhoneAndAddress() {

        Customer updated = new Customer();
        updated.setName("Updated Name");
        updated.setPhone("8888888888");
        updated.setAddress("Ghaziabad");

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.updateMyProfile(
                "owner@example.com",
                updated
        );

        assertEquals("Updated Name", result.getName());
        assertEquals("8888888888", result.getPhone());
        assertEquals("Ghaziabad", result.getAddress());
        assertEquals("owner@example.com", result.getEmail());

        verify(customerRepository).save(customer);
    }

    @Test
    void updateMyProfileShouldTrimCustomerName() {

        Customer updated = new Customer();
        updated.setName("  Updated Name  ");

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.updateMyProfile(
                "owner@example.com",
                updated
        );

        assertEquals("Updated Name", result.getName());
    }

    @Test
    void updateMyProfileShouldPreserveNameWhenNameIsBlank() {

        Customer updated = new Customer();
        updated.setName("   ");

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.updateMyProfile(
                "owner@example.com",
                updated
        );

        assertEquals("Test Customer", result.getName());
    }

    @Test
    void updateMyProfileShouldPreservePhoneWhenPhoneIsNull() {

        Customer updated = new Customer();
        updated.setName("New Name");
        updated.setPhone(null);

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer result = customerService.updateMyProfile(
                "owner@example.com",
                updated
        );

        assertEquals("9876543210", result.getPhone());
    }

    @Test
    void updateMyProfileShouldCreateProfileWhenMissing() {

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Customer updated = new Customer();
        updated.setName("New Customer Name");
        updated.setPhone("7777777777");
        updated.setAddress("Delhi");

        Customer result = customerService.updateMyProfile(
                "owner@example.com",
                updated
        );

        assertNotNull(result);
        assertEquals("New Customer Name", result.getName());
        assertEquals("owner@example.com", result.getEmail());
        assertEquals("7777777777", result.getPhone());
        assertEquals("Delhi", result.getAddress());

        // First save creates the profile.
        // Second save persists the profile updates.
        verify(customerRepository, times(2))
                .save(any(Customer.class));
    }

    @Test
    void updateMyProfileShouldRejectUnknownAuthenticatedUser() {

        when(customerRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerService.updateMyProfile(
                        "missing@example.com",
                        customer
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(customerRepository, never()).save(any(Customer.class));
    }
}
