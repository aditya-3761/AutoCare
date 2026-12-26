
package com.autocare.backend.service;

import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.User;

import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    // ADMIN: CREATE CUSTOMER PROFILE
    @Transactional
    public Customer createCustomer(Customer customer) {

        if (customer == null ||
                customer.getName() == null ||
                customer.getName().isBlank() ||
                customer.getEmail() == null ||
                customer.getEmail().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name and email are required");
        }

        String email = customer.getEmail().trim().toLowerCase();

        if (customerRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer already exists");
        }

        customer.setName(customer.getName().trim());
        customer.setEmail(email);

        // Synchronize name if a login account already exists.
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setFullName(customer.getName());
            userRepository.save(user);
        });

        return customerRepository.save(customer);
    }

    // ADMIN: GET ALL CUSTOMERS
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    // ADMIN: GET CUSTOMER BY ID
    public Customer getCustomerById(Long id) {

        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"));
    }

    // ADMIN: UPDATE CUSTOMER
    @Transactional
    public Customer updateCustomer(Long id, Customer customer) {

        Customer existingCustomer = getCustomerById(id);

        if (customer == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer details are required");
        }

        if (customer.getName() != null &&
                !customer.getName().isBlank()) {

            String name = customer.getName().trim();
            existingCustomer.setName(name);

            userRepository.findByEmail(existingCustomer.getEmail())
                    .ifPresent(user -> {
                        user.setFullName(name);
                        userRepository.save(user);
                    });
        }

        if (customer.getPhone() != null) {
            existingCustomer.setPhone(customer.getPhone());
        }

        if (customer.getAddress() != null) {
            existingCustomer.setAddress(customer.getAddress());
        }

        // Email is intentionally not changed here.
        return customerRepository.save(existingCustomer);
    }

    // ADMIN: DELETE CUSTOMER
    @Transactional
    public void deleteCustomer(Long id) {

        Customer customer = getCustomerById(id);

        customerRepository.delete(customer);
    }

    // CREATE CUSTOMER PROFILE IF MISSING
    private Customer getOrCreateCustomerProfile(String email) {

        String normalizedEmail = email.trim().toLowerCase();

        return customerRepository.findByEmail(normalizedEmail)
                .orElseGet(() -> {

                    User user = userRepository.findByEmail(normalizedEmail)
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Authenticated user not found"));

                    Customer customer = new Customer();
                    customer.setName(user.getFullName());
                    customer.setEmail(user.getEmail());

                    return customerRepository.save(customer);
                });
    }

    // CUSTOMER: GET OWN PROFILE
    @Transactional
    public Customer getMyProfile(String email) {
        return getOrCreateCustomerProfile(email);
    }

    // CUSTOMER: UPDATE OWN PROFILE
    @Transactional
    public Customer updateMyProfile(
            String email,
            Customer customer) {

        if (customer == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer details are required");
        }

        Customer existingCustomer =
                getOrCreateCustomerProfile(email);

        if (customer.getName() != null &&
                !customer.getName().isBlank()) {

            String name = customer.getName().trim();
            existingCustomer.setName(name);

            userRepository.findByEmail(email.trim().toLowerCase())
                    .ifPresent(user -> {
                        user.setFullName(name);
                        userRepository.save(user);
                    });
        }

        if (customer.getPhone() != null) {
            existingCustomer.setPhone(customer.getPhone());
        }

        if (customer.getAddress() != null) {
            existingCustomer.setAddress(customer.getAddress());
        }

        // Customer cannot change login email through this endpoint.
        return customerRepository.save(existingCustomer);
    }
}
