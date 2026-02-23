package com.karanbir.trackdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.karanbir.trackdesk.dto.CustomerRequest;
import com.karanbir.trackdesk.dto.CustomerResponse;
import com.karanbir.trackdesk.exception.GlobalExceptionHandler;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
@Import(GlobalExceptionHandler.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerService customerService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getAllCustomers_returns200() throws Exception {
        CustomerResponse r = new CustomerResponse(1L, "Alice", "alice@example.com", "555-0101");
        when(customerService.getAllCustomers()).thenReturn(List.of(r));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice"));
    }

    @Test
    void getCustomerById_notFound_returns404() throws Exception {
        when(customerService.getCustomerById(99L))
                .thenThrow(new ResourceNotFoundException("Customer not found with id: 99"));

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void createCustomer_validInput_returns201() throws Exception {
        CustomerRequest req = new CustomerRequest();
        req.setName("Bob");
        req.setEmail("bob@example.com");

        CustomerResponse res = new CustomerResponse(2L, "Bob", "bob@example.com", null);
        when(customerService.createCustomer(any())).thenReturn(res);

        mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void createCustomer_missingName_returns400() throws Exception {
        CustomerRequest req = new CustomerRequest();
        req.setEmail("bob@example.com");
        // name intentionally missing

        mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists());
    }

    @Test
    void createCustomer_invalidEmail_returns400() throws Exception {
        CustomerRequest req = new CustomerRequest();
        req.setName("Bob");
        req.setEmail("not-an-email");

        mockMvc.perform(post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateCustomer_validInput_returns200() throws Exception {
        CustomerRequest req = new CustomerRequest();
        req.setName("Alice Updated");
        req.setEmail("alice2@example.com");

        CustomerResponse res = new CustomerResponse(1L, "Alice Updated", "alice2@example.com", null);
        when(customerService.updateCustomer(eq(1L), any())).thenReturn(res);

        mockMvc.perform(put("/api/customers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"));
    }

    @Test
    void deleteCustomer_returns204() throws Exception {
        doNothing().when(customerService).deleteCustomer(1L);

        mockMvc.perform(delete("/api/customers/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteCustomer_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Customer not found with id: 99"))
                .when(customerService).deleteCustomer(99L);

        mockMvc.perform(delete("/api/customers/99"))
                .andExpect(status().isNotFound());
    }
}
