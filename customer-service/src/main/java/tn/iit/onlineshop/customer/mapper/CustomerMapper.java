package tn.iit.onlineshop.customer.mapper;

import tn.iit.onlineshop.customer.dto.CustomerRequest;
import tn.iit.onlineshop.customer.dto.CustomerResponse;
import tn.iit.onlineshop.customer.entity.Customer;

import java.util.Locale;

/** Converts between the JPA entity and the DTOs (the entity never leaves the service). */
public final class CustomerMapper {

    private CustomerMapper() {
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static Customer toEntity(CustomerRequest request) {
        return new Customer(request.firstName().trim(), request.lastName().trim(), normalizeEmail(request.email()),
                blankToNull(request.phone()), blankToNull(request.address()));
    }

    public static void updateEntity(Customer customer, CustomerRequest request) {
        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setEmail(normalizeEmail(request.email()));
        customer.setPhone(blankToNull(request.phone()));
        customer.setAddress(blankToNull(request.address()));
    }

    public static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getEmail(), customer.getPhone(), customer.getAddress());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
