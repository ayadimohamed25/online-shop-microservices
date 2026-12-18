package tn.iit.onlineshop.order.client;

/** Body of POST /api/products/{id}/decrease-stock in product-service. */
public record DecreaseStockRequest(Integer quantity) {
}
