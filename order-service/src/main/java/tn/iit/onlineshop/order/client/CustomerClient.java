package tn.iit.onlineshop.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** OpenFeign client for customer-service. The URL comes from services.customer.url (CUSTOMER_SERVICE_URL in Docker). */
@FeignClient(name = "customer-service", url = "${services.customer.url}")
public interface CustomerClient {

    @GetMapping("/api/customers/{id}")
    CustomerInfo getCustomer(@PathVariable("id") Long id);
}
