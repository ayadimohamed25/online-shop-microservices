package tn.iit.onlineshop.order.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.iit.onlineshop.order.dto.CreateOrderRequest;
import tn.iit.onlineshop.order.dto.OrderItemResponse;
import tn.iit.onlineshop.order.dto.OrderResponse;
import tn.iit.onlineshop.order.entity.OrderStatus;
import tn.iit.onlineshop.order.exception.ConflictException;
import tn.iit.onlineshop.order.exception.ResourceNotFoundException;
import tn.iit.onlineshop.order.exception.ServiceUnavailableException;
import tn.iit.onlineshop.order.service.OrderService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String BODY = "{\"customerId\":1,\"items\":[{\"productId\":1,\"quantity\":2}]}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void create_valid_returns201() throws Exception {
        OrderResponse response = new OrderResponse(1L, 1L, "Amine Ben Salah", LocalDateTime.of(2026, 12, 18, 17, 42),
                OrderStatus.CREATED, new BigDecimal("4998.000"),
                List.of(new OrderItemResponse(1L, "Laptop", new BigDecimal("2499.000"), 2, new BigDecimal("4998.000"))));
        when(orderService.create(any(CreateOrderRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/orders/1")))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.orderDate").value("2026-12-18T17:42:00"))
                .andExpect(jsonPath("$.totalAmount").value(4998.000))
                .andExpect(jsonPath("$.items[0].productName").value("Laptop"));
    }

    @Test
    void create_emptyItems_returns400() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":1,\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.items").value("must contain at least one item"));
    }

    @Test
    void create_badQuantity_returns400() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":1,\"quantity\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").value("customerId is required"))
                .andExpect(jsonPath("$.errors['items[0].quantity']").value("must be greater than 0"));
    }

    @Test
    void create_unknownCustomer_returns404() throws Exception {
        when(orderService.create(any(CreateOrderRequest.class)))
                .thenThrow(new ResourceNotFoundException("Customer with id 1 not found"));

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Customer with id 1 not found"));
    }

    @Test
    void cancel_alreadyCancelled_returns409() throws Exception {
        when(orderService.cancel(5L)).thenThrow(new ConflictException("Order 5 is already cancelled"));

        mockMvc.perform(patch("/api/orders/5/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Order 5 is already cancelled"));
    }

    @Test
    void create_productServiceDown_returns503() throws Exception {
        when(orderService.create(any(CreateOrderRequest.class)))
                .thenThrow(new ServiceUnavailableException("product-service is unavailable", null));

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value("product-service is unavailable"));
    }

    @Test
    void getByCustomer_none_returnsEmptyList() throws Exception {
        when(orderService.findByCustomer(3L)).thenReturn(List.of());

        mockMvc.perform(get("/api/orders/customer/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
