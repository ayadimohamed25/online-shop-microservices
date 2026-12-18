package tn.iit.onlineshop.order.service;

import tn.iit.onlineshop.order.dto.CreateOrderRequest;
import tn.iit.onlineshop.order.dto.OrderResponse;

import java.util.List;

public interface OrderService {

    OrderResponse create(CreateOrderRequest request);

    List<OrderResponse> findAll();

    OrderResponse findById(Long id);

    List<OrderResponse> findByCustomer(Long customerId);

    OrderResponse cancel(Long id);
}
