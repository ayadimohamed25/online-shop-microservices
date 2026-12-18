package tn.iit.onlineshop.order.mapper;

import tn.iit.onlineshop.order.dto.OrderItemResponse;
import tn.iit.onlineshop.order.dto.OrderResponse;
import tn.iit.onlineshop.order.entity.Order;
import tn.iit.onlineshop.order.entity.OrderItem;

/** Converts the JPA entities into DTOs (the entities never leave the service). */
public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getCustomerName(), order.getOrderDate(),
                order.getStatus(), order.getTotalAmount(),
                order.getItems().stream().map(OrderMapper::toItemResponse).toList());
    }

    public static OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(item.getProductId(), item.getProductName(), item.getUnitPrice(),
                item.getQuantity(), item.getLineTotal());
    }
}
