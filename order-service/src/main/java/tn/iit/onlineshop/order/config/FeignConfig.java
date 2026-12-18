package tn.iit.onlineshop.order.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/**
 * Turns on OpenFeign and scans the client package (ProductClient, CustomerClient).
 * Kept in its own configuration class (not on the main class) so @WebMvcTest slice tests
 * don't try to create the Feign clients.
 */
@Configuration
@EnableFeignClients(basePackages = "tn.iit.onlineshop.order.client")
public class FeignConfig {
}
