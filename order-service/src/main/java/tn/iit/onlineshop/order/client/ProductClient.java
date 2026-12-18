package tn.iit.onlineshop.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * OpenFeign client for product-service. Feign generates the HTTP code from this interface.
 * The URL comes from services.product.url (PRODUCT_SERVICE_URL in Docker).
 */
@FeignClient(name = "product-service", url = "${services.product.url}")
public interface ProductClient {

    @GetMapping("/api/products/{id}")
    ProductInfo getProduct(@PathVariable("id") Long id);

    @PostMapping("/api/products/{id}/decrease-stock")
    ProductInfo decreaseStock(@PathVariable("id") Long id, @RequestBody DecreaseStockRequest request);
}
