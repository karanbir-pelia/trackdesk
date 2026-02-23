package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.CustomerRequest;
import com.karanbir.trackdesk.dto.CustomerResponse;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.model.Customer;
import com.karanbir.trackdesk.repository.CustomerRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final Counter customerCreatedCounter;
    private final Counter customerNotFoundCounter;

    public CustomerServiceImpl(CustomerRepository customerRepository, MeterRegistry registry) {
        this.customerRepository = customerRepository;
        this.customerCreatedCounter = Counter.builder("trackdesk.customers.created")
                .description("Total customers created")
                .register(registry);
        this.customerNotFoundCounter = Counter.builder("trackdesk.customers.not_found")
                .description("Total customer lookup misses")
                .register(registry);
    }

    @Override
    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public CustomerResponse getCustomerById(Long id) {
        return customerRepository.findById(id)
                .map(this::toResponse)
                .orElseGet(() -> {
                    customerNotFoundCounter.increment();
                    throw new ResourceNotFoundException("Customer not found with id: " + id);
                });
    }

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = new Customer(request.getName(), request.getEmail(), request.getPhone());
        CustomerResponse response = toResponse(customerRepository.save(customer));
        customerCreatedCounter.increment();
        return response;
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseGet(() -> {
                    customerNotFoundCounter.increment();
                    throw new ResourceNotFoundException("Customer not found with id: " + id);
                });
        customer.setName(request.getName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        return toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        customerRepository.deleteById(id);
    }

    private CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone());
    }
}
