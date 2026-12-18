package tn.iit.onlineshop.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.onlineshop.order.entity.Order;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerIdOrderByOrderDateDesc(Long customerId);
}
