package tn.iit.onlineshop.order.service;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.iit.onlineshop.order.client.CustomerClient;
import tn.iit.onlineshop.order.client.CustomerInfo;
import tn.iit.onlineshop.order.client.DecreaseStockRequest;
import tn.iit.onlineshop.order.client.ProductClient;
import tn.iit.onlineshop.order.client.ProductInfo;
import tn.iit.onlineshop.order.dto.CreateOrderRequest;
import tn.iit.onlineshop.order.dto.OrderItemRequest;
import tn.iit.onlineshop.order.dto.OrderResponse;
import tn.iit.onlineshop.order.entity.Order;
import tn.iit.onlineshop.order.entity.OrderStatus;
import tn.iit.onlineshop.order.exception.ConflictException;
import tn.iit.onlineshop.order.exception.ResourceNotFoundException;
import tn.iit.onlineshop.order.exception.ServiceUnavailableException;
import tn.iit.onlineshop.order.repository.OrderRepository;
import tn.iit.onlineshop.order.service.impl.OrderServiceImpl;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductClient productClient;
    @Mock
    private CustomerClient customerClient;

    @InjectMocks
    private OrderServiceImpl orderService;

    private static final Request REQUEST = Request.create(Request.HttpMethod.GET, "http://remote/api",
            Map.of(), null, StandardCharsets.UTF_8, null);

    private static FeignException httpError(int status, String body) {
        Response response = Response.builder().status(status).reason("error").request(REQUEST)
                .headers(Map.of()).body(body, StandardCharsets.UTF_8).build();
        return FeignException.errorStatus("Client#method", response);
    }

    private static RetryableException connectionRefused() {
        return new RetryableException(-1, "Connection refused", Request.HttpMethod.GET,
                (Throwable) null, (Long) null, REQUEST);
    }

    private static final CustomerInfo CUSTOMER =
            new CustomerInfo(1L, "Amine", "Ben Salah", "amine.bensalah@gmail.com", "22345678", "Tunis");
    private static final ProductInfo LAPTOP = new ProductInfo(1L, "Laptop", "", new BigDecimal("2499.000"), 10);
    private static final ProductInfo MOUSE = new ProductInfo(2L, "Mouse", "", new BigDecimal("35.500"), 20);

    private CreateOrderRequest request(OrderItemRequest... items) {
        return new CreateOrderRequest(1L, List.of(items));
    }

    @Test
    void create_computesTotalFromProductServicePrices_andMergesDuplicates() {
        when(customerClient.getCustomer(1L)).thenReturn(CUSTOMER);
        when(productClient.getProduct(1L)).thenReturn(LAPTOP);
        when(productClient.getProduct(2L)).thenReturn(MOUSE);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(10L);
            return o;
        });

        // Mouse appears twice (1 + 2): it must become one line with quantity 3
        OrderResponse response = orderService.create(request(
                new OrderItemRequest(1L, 1), new OrderItemRequest(2L, 1), new OrderItemRequest(2L, 2)));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.customerName()).isEqualTo("Amine Ben Salah");
        assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(1).quantity()).isEqualTo(3);
        assertThat(response.items().get(1).lineTotal()).isEqualByComparingTo("106.500");
        // 2499.000 + 3 x 35.500 = 2605.500
        assertThat(response.totalAmount()).isEqualByComparingTo("2605.500");
        verify(productClient).decreaseStock(1L, new DecreaseStockRequest(1));
        verify(productClient).decreaseStock(2L, new DecreaseStockRequest(3));
    }

    @Test
    void create_unknownCustomer_throws404() {
        when(customerClient.getCustomer(1L)).thenThrow(httpError(404, "{\"message\":\"Customer with id 1 not found\"}"));

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Customer with id 1 not found");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void create_unknownProduct_throws404_andNothingIsDecreased() {
        when(customerClient.getCustomer(1L)).thenReturn(CUSTOMER);
        when(productClient.getProduct(1L)).thenReturn(LAPTOP);
        when(productClient.getProduct(99L)).thenThrow(httpError(404, ""));

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1), new OrderItemRequest(99L, 1))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product with id 99 not found");
        verify(productClient, never()).decreaseStock(anyLong(), any());
    }

    @Test
    void create_notEnoughStock_throws409_beforeAnyDecrease() {
        when(customerClient.getCustomer(1L)).thenReturn(CUSTOMER);
        when(productClient.getProduct(1L)).thenReturn(LAPTOP);
        when(productClient.getProduct(2L)).thenReturn(MOUSE);

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1), new OrderItemRequest(2L, 50))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Not enough stock for product 2: requested 50, available 20");
        verify(productClient, never()).decreaseStock(anyLong(), any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void create_remote409OnDecrease_reusesRemoteMessage() {
        when(customerClient.getCustomer(1L)).thenReturn(CUSTOMER);
        when(productClient.getProduct(1L)).thenReturn(LAPTOP);
        when(productClient.decreaseStock(eq(1L), any())).thenThrow(httpError(409,
                "{\"status\":409,\"message\":\"Not enough stock for product 1: requested 1, available 0\"}"));

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Not enough stock for product 1: requested 1, available 0");
    }

    @Test
    void create_productServiceDown_throws503() {
        when(customerClient.getCustomer(1L)).thenReturn(CUSTOMER);
        when(productClient.getProduct(1L)).thenThrow(connectionRefused());

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessage("product-service is unavailable");
    }

    @Test
    void create_customerServiceDown_throws503() {
        when(customerClient.getCustomer(1L)).thenThrow(connectionRefused());

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessage("customer-service is unavailable");
    }

    @Test
    void create_remote500_isTreatedAsUnavailable() {
        when(customerClient.getCustomer(1L)).thenThrow(httpError(500, "{}"));

        assertThatThrownBy(() -> orderService.create(request(new OrderItemRequest(1L, 1))))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessage("customer-service is unavailable");
    }

    @Test
    void cancel_twice_throws409() {
        Order order = new Order(1L, "Amine Ben Salah", LocalDateTime.now(), OrderStatus.CREATED);
        order.setId(5L);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(orderService.cancel(5L).status()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> orderService.cancel(5L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Order 5 is already cancelled");
    }

    @Test
    void findById_unknown_throws404() {
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Order with id 999 not found");
    }
}
