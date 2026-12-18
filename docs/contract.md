# Online Shop - API contract

> Updated to follow the course conventions (see `docs/course-conventions.md`):
> Spring Boot **4.2.0** + Spring Cloud **2026.0.0**, error field **`errors`** (Session 3 name),
> gateway built with **Spring Cloud Gateway Server WebMVC**.

## General conventions

- JDK 21, Spring Boot 4.2.0, Spring Cloud 2026.0.0 (same versions in every service).
- Maven, groupId `tn.iit`, Maven wrapper (`mvnw`) in every project.
- Packages: `tn.iit.onlineshop.product`, `tn.iit.onlineshop.customer`, `tn.iit.onlineshop.order`, `tn.iit.onlineshop.gateway`.
- Layers in each business service: `controller`, `service` (interface + impl), `repository`, `dto` (Java records),
  `entity`, `mapper`, `exception` (+ `config` for sample data, `client` for Feign clients in order-service).
  Entities are never returned by controllers, only DTOs.
- `jakarta.validation` on request DTOs, `@Valid` in controllers.
- Each service has its OWN H2 in-memory database (`jdbc:h2:mem:<service>db`), H2 console at `/h2-console`,
  sample data at startup. No table is shared.
- All endpoints under `/api/...`. Clients call ONLY the gateway on port 8080.
- Every service exposes `/actuator/health`.

## Ports and owners

| Service | Owner | Port | Main endpoints | Calls |
|---|---|---|---|---|
| api-gateway | Mohamed Aziz Krid | 8080 | routes `/api/products/**`, `/api/customers/**`, `/api/orders/**` | all services |
| product-service | Mohamed Aziz Krid | 8081 | `GET/POST /api/products`, `GET/PUT/DELETE /api/products/{id}`, `POST /api/products/{id}/decrease-stock` | - |
| customer-service | Ahmed Mhiri | 8082 | `GET/POST /api/customers`, `GET/PUT/DELETE /api/customers/{id}` | - |
| order-service | Mohamed Ayadi | 8083 | `POST/GET /api/orders`, `GET /api/orders/{id}`, `GET /api/orders/customer/{customerId}`, `PATCH /api/orders/{id}/cancel` | product-service, customer-service |

Docker Compose service names = hostnames: `api-gateway`, `product-service`, `customer-service`, `order-service`.

## Common JSON error format (every service, every error)

```json
{
  "timestamp": "2026-12-18T17:42:00",
  "status": 404,
  "error": "Not Found",
  "message": "Product with id 99 not found",
  "path": "/api/products/99",
  "errors": { "price": "must be greater than 0" }
}
```

`errors` only for 400 validation errors (`@JsonInclude(NON_EMPTY)`), field name taken from the Session 3 `ErrorResponse`.

| Status | When |
|---|---|
| 400 | invalid data (validation -> `"Validation failed"`, malformed JSON -> `"Malformed JSON request"`, wrong type in a path variable) |
| 404 | unknown id |
| 409 | business conflict (duplicate email/name, not enough stock, order already cancelled) |
| 503 | a service this service calls is down or unreachable |
| 500 | anything unexpected (generic message, no stack trace) |

Each business service has a `@RestControllerAdvice GlobalExceptionHandler` handling:
`MethodArgumentNotValidException` (400), `HttpMessageNotReadableException` (400),
`MethodArgumentTypeMismatchException` (400), `ResourceNotFoundException` (404),
`ConflictException` + `DataIntegrityViolationException` (409),
`ServiceUnavailableException` + `FeignException` (503, order-service), `Exception` (500).

## product-service (8081)

- Product: id (Long, generated), name (unique), description, price (BigDecimal), stock (Integer)
- ProductRequest: name `@NotBlank` max 100; description max 500 optional; price `@NotNull @Positive`; stock `@NotNull @PositiveOrZero`
- ProductResponse: id, name, description, price, stock

| Method | Path | Result |
|---|---|---|
| GET | /api/products | 200 list |
| GET | /api/products/{id} | 200 / 404 |
| POST | /api/products | 201 + Location / 400 / 409 duplicate name |
| PUT | /api/products/{id} | 200 / 400 / 404 / 409 duplicate name |
| DELETE | /api/products/{id} | 204 / 404 |
| POST | /api/products/{id}/decrease-stock | body `{"quantity": 2}` (`@NotNull @Positive`), `@Transactional` -> 200 ProductResponse with new stock / 404 / 409 `"Not enough stock for product 3: requested 5, available 2"` |

Sample data: Laptop 2499.000, Mouse 35.500, Keyboard 89.900, Monitor 650.000, USB-C Hub 120.000;
stock between 5 and 20, except one product with stock 0 (USB-C Hub, for the 409 demo).

## customer-service (8082)

- Customer: id (Long, generated), firstName, lastName, email (unique, stored lower case), phone, address
- CustomerRequest: firstName `@NotBlank`; lastName `@NotBlank`; email `@NotBlank @Email`; phone optional `@Pattern` 8 digits; address optional
- CustomerResponse: id, firstName, lastName, email, phone, address

| Method | Path | Result |
|---|---|---|
| GET | /api/customers | 200 list |
| GET | /api/customers/{id} | 200 / 404 |
| POST | /api/customers | 201 + Location / 400 / 409 duplicate email |
| PUT | /api/customers/{id} | 200 / 400 / 404 / 409 duplicate email |
| DELETE | /api/customers/{id} | 204 / 404 |

Sample data: 3 customers with Tunisian names and phone numbers.

## order-service (8083)

- Order (table `orders`): id, customerId, customerName (copied at creation), orderDate (LocalDateTime),
  status (enum `CREATED`, `CANCELLED`), totalAmount (BigDecimal), items (one-to-many OrderItem, cascade all, orphanRemoval)
- OrderItem: id, productId, productName, unitPrice, quantity, lineTotal
- CreateOrderRequest: customerId `@NotNull`; items `@NotEmpty @Valid` list of OrderItemRequest { productId `@NotNull`, quantity `@NotNull @Positive` }
- OrderResponse: id, customerId, customerName, orderDate, status, totalAmount, items [productId, productName, unitPrice, quantity, lineTotal]

`POST /api/orders` -> 201, `@Transactional`:
1. GET customer-service `/api/customers/{customerId}` (remote 404 -> our 404 `"Customer with id X not found"`)
2. merge duplicate productIds in the request (sum quantities)
3. GET each product (remote 404 -> our 404 `"Product with id X not found"`); check stock >= quantity for ALL items before changing anything (else 409)
4. POST `/api/products/{id}/decrease-stock` for each item (remote 409 -> our 409)
5. unitPrice from product-service (never from the client), lineTotal = unitPrice * quantity, totalAmount = sum (BigDecimal)
6. save with status `CREATED`

customer-service down -> 503 `"customer-service is unavailable"`; product-service down -> 503 `"product-service is unavailable"`.

| Method | Path | Result |
|---|---|---|
| GET | /api/orders | 200 list |
| GET | /api/orders/{id} | 200 / 404 |
| GET | /api/orders/customer/{customerId} | 200 list (empty if none) |
| PATCH | /api/orders/{id}/cancel | 200 status CANCELLED / 404 / 409 `"Order X is already cancelled"` |

OpenFeign (`@EnableFeignClients`): `ProductClient` url `${services.product.url}`, `CustomerClient` url `${services.customer.url}`

```properties
services.product.url=${PRODUCT_SERVICE_URL:http://localhost:8081}
services.customer.url=${CUSTOMER_SERVICE_URL:http://localhost:8082}
```

Short timeouts (connect 2s, read 5s). Failure handling in the service layer:
`FeignException.NotFound` -> `ResourceNotFoundException`; `FeignException.Conflict` -> `ConflictException`
(remote message reused); `RetryableException`, connection errors, remote 5xx -> `ServiceUnavailableException`.

Known limitation: stock isn't restored when an order is cancelled, and if decrease-stock fails halfway there is no
rollback across services (would need a Saga / compensation). Checking all stock first makes this rare.

## api-gateway (8080)

- Spring Cloud Gateway **Server WebMVC** (as in class).
- Routes (`application.yml`, `spring.cloud.gateway.server.webmvc.routes`):
  - `/api/products/**`  -> `${PRODUCT_SERVICE_URL:http://localhost:8081}`
  - `/api/customers/**` -> `${CUSTOMER_SERVICE_URL:http://localhost:8082}`
  - `/api/orders/**`    -> `${ORDER_SERVICE_URL:http://localhost:8083}`
- When a target service is down: 503 in the common JSON error format (`"product-service is unavailable"`),
  via a `@RestControllerAdvice` that handles connection errors (servlet gateway, so no reactive `ErrorWebExceptionHandler`).
- CORS allowed for `http://localhost:*`.
