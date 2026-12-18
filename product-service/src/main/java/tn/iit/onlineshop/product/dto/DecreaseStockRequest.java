package tn.iit.onlineshop.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DecreaseStockRequest(
        @NotNull(message = "quantity is required")
        @Positive(message = "must be greater than 0")
        Integer quantity
) {
}
