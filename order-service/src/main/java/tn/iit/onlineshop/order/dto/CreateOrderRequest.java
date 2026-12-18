package tn.iit.onlineshop.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** The client only sends ids and quantities: prices always come from product-service. */
public record CreateOrderRequest(
        @NotNull(message = "customerId is required")
        Long customerId,

        @NotEmpty(message = "must contain at least one item")
        List<@Valid @NotNull(message = "item must not be null") OrderItemRequest> items
) {
}
