package tn.iit.onlineshop.customer.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.onlineshop.customer.dto.CustomerRequest;
import tn.iit.onlineshop.customer.dto.CustomerResponse;
import tn.iit.onlineshop.customer.entity.Customer;
import tn.iit.onlineshop.customer.exception.ConflictException;
import tn.iit.onlineshop.customer.exception.ResourceNotFoundException;
import tn.iit.onlineshop.customer.mapper.CustomerMapper;
import tn.iit.onlineshop.customer.repository.CustomerRepository;
import tn.iit.onlineshop.customer.service.CustomerService;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerServiceImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public List<CustomerResponse> findAll() {
        return customerRepository.findAll().stream().map(CustomerMapper::toResponse).toList();
    }

    @Override
    public CustomerResponse findById(Long id) {
        return CustomerMapper.toResponse(getCustomer(id));
    }

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        String email = CustomerMapper.normalizeEmail(request.email());
        if (customerRepository.existsByEmail(email)) {
            throw duplicateEmail(email);
        }
        Customer saved = customerRepository.save(CustomerMapper.toEntity(request));
        return CustomerMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = getCustomer(id);
        String email = CustomerMapper.normalizeEmail(request.email());
        if (customerRepository.existsByEmailAndIdNot(email, id)) {
            throw duplicateEmail(email);
        }
        CustomerMapper.updateEntity(customer, request);
        return CustomerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        customerRepository.delete(getCustomer(id));
    }

    private Customer getCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer with id " + id + " not found"));
    }

    private ConflictException duplicateEmail(String email) {
        return new ConflictException("Customer with email '" + email + "' already exists");
    }
}
