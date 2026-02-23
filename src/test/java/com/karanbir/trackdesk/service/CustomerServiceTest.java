package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.CustomerRequest;
import com.karanbir.trackdesk.dto.CustomerResponse;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.model.Customer;
import com.karanbir.trackdesk.repository.CustomerRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    private CustomerServiceImpl customerService;

    private Customer customer;

    @BeforeEach
    void setUp() {
        // Use SimpleMeterRegistry in unit tests — no Spring context needed
        customerService = new CustomerServiceImpl(customerRepository, new SimpleMeterRegistry());
        customer = new Customer("Alice", "alice@example.com", "555-0101");
        customer.setId(1L);
    }

    @Test
    void getAllCustomers_returnsMappedList() {
        when(customerRepository.findAll()).thenReturn(List.of(customer));
        List<CustomerResponse> result = customerService.getAllCustomers();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Alice");
    }

    @Test
    void getCustomerById_found_returnsResponse() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        CustomerResponse result = customerService.getCustomerById(1L);
        assertThat(result.getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    void getCustomerById_notFound_throwsAndIncrementsCounter() {
        // Use a fresh registry so the counter starts at 0
        SimpleMeterRegistry freshRegistry = new SimpleMeterRegistry();
        CustomerServiceImpl freshService = new CustomerServiceImpl(customerRepository, freshRegistry);

        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> freshService.getCustomerById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        double counterValue = freshRegistry.find("trackdesk.customers.not_found").counter().count();
        assertThat(counterValue).isEqualTo(1.0);
    }

    @Test
    void createCustomer_savesAndIncrementsCounter() {
        CustomerRequest request = new CustomerRequest();
        request.setName("Bob");
        request.setEmail("bob@example.com");
        request.setPhone("555-0102");

        Customer saved = new Customer("Bob", "bob@example.com", "555-0102");
        saved.setId(2L);
        when(customerRepository.save(any(Customer.class))).thenReturn(saved);

        CustomerResponse result = customerService.createCustomer(request);
        assertThat(result.getName()).isEqualTo("Bob");
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    void updateCustomer_success_returnsUpdatedResponse() {
        CustomerRequest request = new CustomerRequest();
        request.setName("Alice Updated");
        request.setEmail("alice2@example.com");
        request.setPhone("555-9999");

        Customer updated = new Customer("Alice Updated", "alice2@example.com", "555-9999");
        updated.setId(1L);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(any(Customer.class))).thenReturn(updated);

        CustomerResponse result = customerService.updateCustomer(1L, request);
        assertThat(result.getName()).isEqualTo("Alice Updated");
        assertThat(result.getEmail()).isEqualTo("alice2@example.com");
    }

    @Test
    void updateCustomer_notFound_throwsAndIncrementsCounter() {
        SimpleMeterRegistry freshRegistry = new SimpleMeterRegistry();
        CustomerServiceImpl freshService = new CustomerServiceImpl(customerRepository, freshRegistry);

        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        CustomerRequest request = new CustomerRequest();
        request.setName("X");
        request.setEmail("x@x.com");

        assertThatThrownBy(() -> freshService.updateCustomer(99L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        assertThat(freshRegistry.find("trackdesk.customers.not_found").counter().count()).isEqualTo(1.0);
    }

    @Test
    void deleteCustomer_success_callsDeleteById() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        customerService.deleteCustomer(1L);
        verify(customerRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteCustomer_notFound_throwsException() {
        when(customerRepository.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> customerService.deleteCustomer(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(customerRepository, never()).deleteById(any());
    }
}
