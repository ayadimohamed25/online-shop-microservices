package tn.iit.onlineshop.customer.service;

import tn.iit.onlineshop.customer.dto.CustomerRequest;
import tn.iit.onlineshop.customer.dto.CustomerResponse;

import java.util.List;

public interface CustomerService {

    List<CustomerResponse> findAll();

    CustomerResponse findById(Long id);

    CustomerResponse create(CustomerRequest request);

    CustomerResponse update(Long id, CustomerRequest request);

    void delete(Long id);
}
