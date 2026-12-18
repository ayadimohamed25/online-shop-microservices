package tn.iit.onlineshop.customer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.onlineshop.customer.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
