package tn.iit.onlineshop.gateway.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayExceptionHandlerTest {

    @Test
    void serviceFor_mapsPathToServiceName() {
        assertThat(GatewayExceptionHandler.serviceFor("/api/products/3")).isEqualTo("product-service");
        assertThat(GatewayExceptionHandler.serviceFor("/api/customers")).isEqualTo("customer-service");
        assertThat(GatewayExceptionHandler.serviceFor("/api/orders/customer/1")).isEqualTo("order-service");
        assertThat(GatewayExceptionHandler.serviceFor("/other")).isEqualTo("target service");
    }
}
