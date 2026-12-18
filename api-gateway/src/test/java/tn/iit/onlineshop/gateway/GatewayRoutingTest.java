package tn.iit.onlineshop.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Routes point to port 1, where nothing listens: the gateway must answer 503 in the common JSON format. */
@SpringBootTest(properties = {
        "PRODUCT_SERVICE_URL=http://localhost:1",
        "CUSTOMER_SERVICE_URL=http://localhost:1",
        "ORDER_SERVICE_URL=http://localhost:1"
})
@AutoConfigureMockMvc
class GatewayRoutingTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void productServiceDown_returns503Json() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value("product-service is unavailable"))
                .andExpect(jsonPath("$.path").value("/api/products"));
    }

    @Test
    void orderServiceDown_returns503WithServiceName() throws Exception {
        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("order-service is unavailable"));
    }

    @Test
    void unknownPath_returns404Json() throws Exception {
        mockMvc.perform(get("/api/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void corsPreflightFromLocalhost_isAllowed() throws Exception {
        mockMvc.perform(options("/api/products")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }
}
