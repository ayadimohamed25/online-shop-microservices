package tn.iit.onlineshop.customer.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.onlineshop.customer.dto.CustomerRequest;
import tn.iit.onlineshop.customer.dto.CustomerResponse;
import tn.iit.onlineshop.customer.entity.Customer;
import tn.iit.onlineshop.customer.exception.ConflictException;
import tn.iit.onlineshop.customer.exception.ResourceNotFoundException;
import tn.iit.onlineshop.customer.repository.CustomerRepository;
import tn.iit.onlineshop.customer.service.impl.CustomerServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private CustomerRequest request(String email) {
        return new CustomerRequest("Amine", "Ben Salah", email, "22345678", "Tunis");
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer with id 99 not found");
    }

    @Test
    void create_duplicateEmail_throwsConflict_andEmailIsComparedInLowerCase() {
        when(customerRepository.existsByEmail("amine.bensalah@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> customerService.create(request("Amine.BenSalah@Gmail.com")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Customer with email 'amine.bensalah@gmail.com' already exists");
        verify(customerRepository, never()).save(any());
    }

    @Test
    void create_newEmail_storesLowerCase() {
        when(customerRepository.existsByEmail("new.client@gmail.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(4L);
            return c;
        });

        CustomerResponse response = customerService.create(request("New.Client@GMAIL.com"));

        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.email()).isEqualTo("new.client@gmail.com");
    }

    @Test
    void update_emailUsedByAnotherCustomer_throwsConflict() {
        Customer existing = new Customer("Amine", "Ben Salah", "amine.bensalah@gmail.com", null, null);
        existing.setId(1L);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailAndIdNot("yasmine.trabelsi@gmail.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> customerService.update(1L, request("yasmine.trabelsi@gmail.com")))
                .isInstanceOf(ConflictException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void update_unknownId_throwsNotFound() {
        when(customerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.update(42L, request("x@y.tn")))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
