# Online Shop - Spring Boot Microservices

**Team AKM** - IIT, 3rd year Computer Science - SOA / Microservices project

| Member | GitHub | Service(s) |
|---|---|---|
| Mohamed Ayadi | [@ayadimohamed25](https://github.com/ayadimohamed25) | order-service |
| Mohamed Aziz Krid | | api-gateway, product-service |
| Ahmed Mhiri | | customer-service |

## Topic

An **online shop** split into independent microservices: a product catalogue with stock, a customer
directory and an ordering service. Clients only talk to an **API gateway**. The order service calls the
product and customer services with **OpenFeign** to check the customer, read prices, check and decrease stock.
Every service has its own H2 database, its own Dockerfile, and everything starts with one `docker compose up`.

## Architecture

```mermaid
flowchart LR
    client([Client<br/>Postman / curl / browser])

    subgraph docker["Docker network: online-shop-net"]
        gw["api-gateway<br/>:8080<br/>Spring Cloud Gateway (WebMVC)"]

        subgraph ps["product-service :8081"]
            pApi[REST API] --> pDb[(H2 productdb)]
        end
        subgraph cs["customer-service :8082"]
            cApi[REST API] --> cDb[(H2 customerdb)]
        end
        subgraph os["order-service :8083"]
            oApi[REST API] --> oDb[(H2 orderdb)]
        end
    end

    client -->|"HTTP :8080 only"| gw
    gw -->|"/api/products/**"| pApi
    gw -->|"/api/customers/**"| cApi
    gw -->|"/api/orders/**"| oApi
    oApi -.->|"OpenFeign: GET product,<br/>POST decrease-stock"| pApi
    oApi -.->|"OpenFeign: GET customer"| cApi
```

| Service | Owner | Port | Main endpoints | Calls |
|---|---|---|---|---|
| api-gateway | Mohamed Aziz Krid | 8080 | routes `/api/products/**`, `/api/customers/**`, `/api/orders/**` | all services |
| product-service | Mohamed Aziz Krid | 8081 | `GET/POST /api/products`, `GET/PUT/DELETE /api/products/{id}`, `POST /api/products/{id}/decrease-stock` | - |
| customer-service | Ahmed Mhiri | 8082 | `GET/POST /api/customers`, `GET/PUT/DELETE /api/customers/{id}` | - |
| order-service | Mohamed Ayadi | 8083 | `POST/GET /api/orders`, `GET /api/orders/{id}`, `GET /api/orders/customer/{customerId}`, `PATCH /api/orders/{id}/cancel` | product-service, customer-service |

Each business service has the same layers: `controller` -> `service` (interface + impl) -> `repository` -> `entity`,
with `dto` (Java records, validated with `jakarta.validation`), `mapper` (entity <-> DTO), `exception`
(`GlobalExceptionHandler`) and `config` (sample data). order-service also has a `client` package (Feign clients).
Entities never leave a service: controllers only return DTOs.

## Tech stack

| | Version |
|---|---|
| Java (Eclipse Temurin) | 21 |
| Spring Boot | 4.2.0 (same version as the course labs) |
| Spring Cloud | 2026.0.0 (OpenFeign 5.1.0, Gateway Server WebMVC 5.1.0) |
| Spring Data JPA / Hibernate | from Spring Boot 4.2.0 |
| H2 (in-memory, one database per service) | from Spring Boot 4.2.0 |
| Maven (wrapper `mvnw` in every project) | 3.9 |
| JUnit 5, Mockito, MockMvc (`@WebMvcTest`) | from Spring Boot 4.2.0 |
| Docker / Docker Compose | Docker 29, Compose v2+ |

The course conventions we followed (versions, error format, Feign style, gateway type) are listed in
[docs/course-conventions.md](docs/course-conventions.md); the full API contract is in [docs/contract.md](docs/contract.md).

## Prerequisites

Only **Docker Desktop** (or Docker Engine + Compose). Java and Maven are not needed to run the project:
the services are compiled inside Docker.
(To run the unit tests outside Docker you need JDK 21.)

## How to run

```bash
git clone https://github.com/ayadimohamed25/online-shop-microservices.git
cd online-shop-microservices
docker compose up --build -d
docker compose ps        # wait until the 4 containers are "healthy" (about 1 minute)
```

The first build downloads Maven dependencies and takes a few minutes. Start order: product-service and
customer-service, then order-service (waits for both to be healthy), then api-gateway (waits for all three).

## How to stop

```bash
docker compose down
```

## Ports and URLs

| What | URL |
|---|---|
| **API gateway (use this one)** | http://localhost:8080/api/... |
| Gateway health | http://localhost:8080/actuator/health |
| product-service (direct, for debugging) | http://localhost:8081/api/products - H2 console http://localhost:8081/h2-console |
| customer-service (direct) | http://localhost:8082/api/customers - H2 console http://localhost:8082/h2-console |
| order-service (direct) | http://localhost:8083/api/orders - H2 console http://localhost:8083/h2-console |

H2 console login: JDBC URL `jdbc:h2:mem:productdb` (or `customerdb`, `orderdb`), user `sa`, empty password.

Sample data loaded at startup:

- products: 1 Laptop 2499.000 (stock 10), 2 Mouse 35.500 (20), 3 Keyboard 89.900 (15), 4 Monitor 650.000 (5),
  5 USB-C Hub 120.000 (**stock 0**, for the 409 demo)
- customers: 1 Amine Ben Salah, 2 Yasmine Trabelsi, 3 Khalil Gharbi

The databases are in memory: restarting a container resets its data.

## Main endpoints (through the gateway)

### Products

```http
POST http://localhost:8080/api/products
Content-Type: application/json

{ "name": "Webcam", "description": "HD 1080p webcam", "price": 79.000, "stock": 10 }
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/products/6

{ "id": 6, "name": "Webcam", "description": "HD 1080p webcam", "price": 79.000, "stock": 10 }
```

`POST /api/products/{id}/decrease-stock` with `{"quantity": 2}` returns the product with its new stock
(used by order-service).

### Customers

```http
POST http://localhost:8080/api/customers
Content-Type: application/json

{ "firstName": "Sami", "lastName": "Jlassi", "email": "Sami.Jlassi@Gmail.com", "phone": "20111222", "address": "Bizerte" }
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/customers/4

{ "id": 4, "firstName": "Sami", "lastName": "Jlassi", "email": "sami.jlassi@gmail.com", "phone": "20111222", "address": "Bizerte" }
```

(The email is stored in lower case and must be unique; the phone is optional, exactly 8 digits.)

### Orders

```http
POST http://localhost:8080/api/orders
Content-Type: application/json

{ "customerId": 4, "items": [ { "productId": 6, "quantity": 2 }, { "productId": 2, "quantity": 1 } ] }
```

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/orders/1

{
  "id": 1,
  "customerId": 4,
  "customerName": "Sami Jlassi",
  "orderDate": "2026-12-18T18:43:00",
  "status": "CREATED",
  "totalAmount": 193.500,
  "items": [
    { "productId": 6, "productName": "Webcam", "unitPrice": 79.000, "quantity": 2, "lineTotal": 158.000 },
    { "productId": 2, "productName": "Mouse", "unitPrice": 35.500, "quantity": 1, "lineTotal": 35.500 }
  ]
}
```

What order-service does for `POST /api/orders` (in one `@Transactional` method):

1. `GET customer-service /api/customers/{customerId}` (unknown -> 404 "Customer with id X not found")
2. merges duplicate product ids (quantities are added)
3. `GET product-service /api/products/{id}` for each product, and checks the stock of **all** items before changing anything (not enough -> 409)
4. `POST product-service /api/products/{id}/decrease-stock` for each item
5. takes the unit price **from product-service** (never from the client), `lineTotal = unitPrice x quantity`, `totalAmount = sum`
6. saves the order with status `CREATED`

Other order endpoints: `GET /api/orders`, `GET /api/orders/{id}`, `GET /api/orders/customer/{customerId}`
(empty list if none), `PATCH /api/orders/{id}/cancel` (-> `CANCELLED`, a second cancel gives 409).

## Error format and status codes

Every error from every service (and from the gateway) uses the same JSON body. The field names `status`,
`message` and `errors` come from the course `ErrorResponse` (Session 3); `errors` only appears for validation errors.

```json
{
  "timestamp": "2026-12-18T18:43:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/products",
  "errors": { "price": "must be greater than 0" }
}
```

| Status | When | Example message |
|---|---|---|
| 400 | validation error, malformed JSON, wrong type in the URL (`/api/products/abc`) | `Validation failed`, `Malformed JSON request`, `Invalid value 'abc' for parameter 'id'` |
| 404 | unknown id (also unknown customer/product while creating an order) | `Product with id 99 not found` |
| 409 | duplicate name/email, not enough stock, order already cancelled | `Not enough stock for product 5: requested 1, available 0` |
| 503 | a service is stopped (order-service -> product/customer, or gateway -> any service) | `product-service is unavailable` |
| 500 | anything unexpected (no stack trace is sent) | `An unexpected error occurred` |

How it works: each service has a `@RestControllerAdvice GlobalExceptionHandler`. In order-service, Feign errors are
translated in the service layer: remote 404 -> `ResourceNotFoundException` (404), remote 409 -> `ConflictException`
(409, the remote message is reused), connection refused / timeout / remote 5xx -> `ServiceUnavailableException` (503).
The gateway has its own handler that turns "connection refused" into a 503 naming the service.

## Demo scenario (step by step)

```bash
docker compose up --build -d && docker compose ps
```

1. `GET http://localhost:8080/api/products` and `GET http://localhost:8080/api/customers` -> sample data
2. Create a customer and a product (POST examples above) -> 201 + `Location` header pointing to the gateway
3. Create an order for that customer with 2 products -> 201, check `totalAmount`
4. `GET /api/products/{id}` -> the stock decreased
5. `GET /api/orders/{id}` and `GET /api/orders/customer/{customerId}`
6. Errors:
   - 400: product with `"price": -5`; order with `"items": []`
   - 404: `GET /api/orders/999`; order with `"customerId": 999`; order with `"productId": 999`
   - 409: customer with email `amine.bensalah@gmail.com`; order 500 x Monitor (id 4); order 1 x USB-C Hub (id 5, stock 0); cancel the same order twice
7. 503:
   ```bash
   docker compose stop product-service
   # POST /api/orders -> 503 "product-service is unavailable" (from order-service)
   # GET  /api/products -> 503 "product-service is unavailable" (from the gateway)
   docker compose start product-service    # back after ~20 s
   ```

The whole scenario is automated (it prints every response and checks every status code):

```bash
bash scripts/smoke-test.sh            # add --no-503 to skip stopping product-service
```

## Postman

1. Postman -> **Import** -> choose `postman/online-shop.postman_collection.json`
2. The collection variable `baseUrl` is `http://localhost:8080` (the gateway)
3. Run the folders in order (or "Run collection"): `1. Products`, `2. Customers`, `3. Orders - main scenario`,
   `4. Error cases (400/404/409/503)`. Create requests save `productId`, `customerId` and `orderId` into collection
   variables used by the next requests. Every request has a test that checks the status code.
4. The two 503 requests are skipped by default. To run them: `docker compose stop product-service`, set the
   collection variable `run503` to `true`, send them, then `docker compose start product-service`.

From the command line (Node.js needed):

```bash
npx newman run postman/online-shop.postman_collection.json
```

## Running the tests

Each service is its own Maven project with its own wrapper:

```bash
cd product-service && ./mvnw test      # or mvnw.cmd test on Windows
cd customer-service && ./mvnw test
cd order-service && ./mvnw test
cd api-gateway && ./mvnw test
```

| Service | Tests |
|---|---|
| product-service | Mockito service tests (not found, duplicate name, decrease stock ok / not enough) + `@WebMvcTest` (201, 400, 404, 409) - 16 tests |
| customer-service | Mockito (not found, duplicate email on create and update, lower-case email) + `@WebMvcTest` (201, 400 invalid email, 404, 409) - 11 tests |
| order-service | Mockito with mocked `ProductClient` / `CustomerClient` (total, unknown customer 404, unknown product 404, not enough stock 409, product-service down 503, cancel twice 409...) + `@WebMvcTest` (201, 400, 404, 409, 503) - 18 tests |
| api-gateway | 503 JSON when a service is down, 404 for unknown path, CORS preflight, path -> service name - 6 tests |

## Known limitations

- **No distributed transaction.** The order is saved in order-service's database, but the stock lives in
  product-service's database. If decrease-stock succeeds for the first product and then fails for the second
  (product-service crashes, or another order took the last item in between), the first decrease is **not rolled
  back** across services. Checking the stock of all items before decreasing anything makes this rare; the proper
  fix is a Saga with compensation (an `increase-stock` call) or an outbox + message broker.
- **Cancelling an order does not restore the stock.**
- Data is in memory (H2): it is lost when a container restarts.
- Service URLs are static (Docker Compose hostnames). There is no service discovery (Eureka), no circuit breaker
  (Resilience4j), no authentication and no centralized configuration; these would be the next steps.
- `customerName`, `productName` and `unitPrice` are copied into the order on purpose (a snapshot at order time),
  so later changes in the other services don't change old orders.

## Repository layout

```
api-gateway/        Spring Cloud Gateway (WebMVC), port 8080
product-service/    products and stock, port 8081
customer-service/   customers, port 8082
order-service/      orders, OpenFeign clients, port 8083
postman/            Postman collection (v2.1)
scripts/            smoke-test.sh (full scenario through the gateway)
docs/               contract.md (API contract), course-conventions.md (what we took from the labs)
docker-compose.yml  the 4 services, one network, healthchecks
```
