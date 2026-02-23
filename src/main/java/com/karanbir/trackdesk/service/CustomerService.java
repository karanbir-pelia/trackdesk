package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.CustomerRequest;
import com.karanbir.trackdesk.dto.CustomerResponse;
import java.util.List;

public interface CustomerService {
    List<CustomerResponse> getAllCustomers();

    CustomerResponse getCustomerById(Long id);

    CustomerResponse createCustomer(CustomerRequest request);

    CustomerResponse updateCustomer(Long id, CustomerRequest request);

    void deleteCustomer(Long id);
}
