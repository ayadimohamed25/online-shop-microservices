package tn.iit.onlineshop.order.service.impl;

import feign.FeignException;
import feign.RetryableException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.onlineshop.order.client.CustomerClient;
import tn.iit.onlineshop.order.client.CustomerInfo;
import tn.iit.onlineshop.order.client.DecreaseStockRequest;
import tn.iit.onlineshop.order.client.ProductClient;
import tn.iit.onlineshop.order.client.ProductInfo;
import tn.iit.onlineshop.order.dto.CreateOrderRequest;
import tn.iit.onlineshop.order.dto.OrderItemRequest;
import tn.iit.onlineshop.order.dto.OrderResponse;
import tn.iit.onlineshop.order.entity.Order;
import tn.iit.onlineshop.order.entity.OrderItem;
import tn.iit.onlineshop.order.entity.OrderStatus;
import tn.iit.onlineshop.order.exception.ConflictException;
import tn.iit.onlineshop.order.exception.ResourceNotFoundException;
import tn.iit.onlineshop.order.exception.ServiceUnavailableException;
import tn.iit.onlineshop.order.mapper.OrderMapper;
import tn.iit.onlineshop.order.repository.OrderRepository;
import tn.iit.onlineshop.order.service.OrderService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    static final String PRODUCT_SERVICE = "product-service";
    static final String CUSTOMER_SERVICE = "customer-service";
    private static final Pattern MESSAGE_FIELD = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final CustomerClient customerClient;

    public OrderServiceImpl(OrderRepository orderRepository, ProductClient productClient, CustomerClient customerClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.customerClient = customerClient;
    }

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        // 1) the customer must exist in customer-service
        CustomerInfo customer = remoteCall(CUSTOMER_SERVICE, "Customer", request.customerId(),
                () -> customerClient.getCustomer(request.customerId()));

        // 2) merge duplicate product ids (sum the quantities), keeping the request order
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }

        // 3) read every product and check ALL the stock before changing anything
        Map<Long, ProductInfo> products = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Long productId = entry.getKey();
            ProductInfo product = remoteCall(PRODUCT_SERVICE, "Product", productId,
                    () -> productClient.getProduct(productId));
            if (product.stock() < entry.getValue()) {
                throw new ConflictException("Not enough stock for product " + productId + ": requested "
                        + entry.getValue() + ", available " + product.stock());
            }
            products.put(productId, product);
        }

        // 4) decrease the stock in product-service, 5) price always comes from product-service
        Order order = new Order(customer.id(), customer.fullName(),
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), OrderStatus.CREATED);
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();
            remoteCall(PRODUCT_SERVICE, "Product", productId,
                    () -> productClient.decreaseStock(productId, new DecreaseStockRequest(quantity)));
            ProductInfo product = products.get(productId);
            OrderItem item = new OrderItem(productId, product.name(), product.price(), quantity);
            order.addItem(item);
            total = total.add(item.getLineTotal());
        }
        order.setTotalAmount(total);

        // 6) save with status CREATED
        return OrderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    public List<OrderResponse> findAll() {
        return orderRepository.findAll().stream().map(OrderMapper::toResponse).toList();
    }

    @Override
    public OrderResponse findById(Long id) {
        return OrderMapper.toResponse(getOrder(id));
    }

    @Override
    public List<OrderResponse> findByCustomer(Long customerId) {
        return orderRepository.findByCustomerIdOrderByOrderDateDesc(customerId).stream()
                .map(OrderMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = getOrder(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ConflictException("Order " + id + " is already cancelled");
        }
        order.setStatus(OrderStatus.CANCELLED);
        return OrderMapper.toResponse(orderRepository.save(order));
    }

    private Order getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order with id " + id + " not found"));
    }

    /**
     * Runs a Feign call and turns its failures into our exceptions, naming the remote service:
     * remote 404 -> 404, remote 409 -> 409 (remote message reused),
     * connection refused / timeout / remote 5xx -> 503 "<service> is unavailable".
     */
    private <T> T remoteCall(String service, String resource, Long id, Supplier<T> call) {
        try {
            return call.get();
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException(resource + " with id " + id + " not found");
        } catch (FeignException.Conflict ex) {
            throw new ConflictException(remoteMessage(ex, "Conflict reported by " + service));
        } catch (RetryableException ex) {
            throw new ServiceUnavailableException(service + " is unavailable", ex);
        } catch (FeignException ex) {
            if (ex.status() < 0 || ex.status() >= 500) {
                throw new ServiceUnavailableException(service + " is unavailable", ex);
            }
            throw new IllegalStateException("Unexpected answer from " + service + ": HTTP " + ex.status(), ex);
        }
    }

    /** Reads the "message" field of the remote JSON error body, if there is one. */
    static String remoteMessage(FeignException ex, String fallback) {
        String body = ex.contentUTF8();
        if (body != null) {
            Matcher matcher = MESSAGE_FIELD.matcher(body);
            if (matcher.find()) {
                return matcher.group(1).replace("\\\"", "\"").replace("\\'", "'");
            }
        }
        return fallback;
    }
}
