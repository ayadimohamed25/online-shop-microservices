package tn.iit.onlineshop.order.client;

import java.math.BigDecimal;

/** Product as returned by product-service (its ProductResponse). */
public record ProductInfo(Long id, String name, String description, BigDecimal price, Integer stock) {
}
