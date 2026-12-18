# Course conventions (what we found in the class materials)

This file records what the IIT course labs did, and how the Online Shop project follows them.
Where the class did something differently from the original project brief, **we follow the class**
and the contract (`docs/contract.md`) has been updated to match.

## Sources found

| Source | What it contains |
|---|---|
| `bookapi-session3` (Book API lab, Session 3) | `ErrorResponse`, `GlobalExceptionHandler`, `ResourceNotFoundException`, `ConflictException`, DTO + validation, H2 config |
| `bookapi` (Book API lab, Session 2) | first layered version: controller / service / repository / dto / model, `DataInitializer` for sample data |
| `loanapi` (Loan API lab, Session 4) | OpenFeign client `BookClient` calling the Book API, `@EnableFeignClients`, Feign error handling |
| Local Maven repository (`D:\SoA\local_depot`) | `spring-cloud-starter-gateway-server-webmvc` 5.1.0 (Spring Cloud 2026.0.0) downloaded for the gateway session (Session 5) |
| `Lab1_Docker.pdf` (Hamdi KCHAOU) | Docker basics: `docker pull/run/ps/exec/logs/stop`, `-p HOST:CONTAINER`, `-d`, volumes |

**Not found:** the Session 5 gateway source code and a class Dockerfile / docker-compose file.
For those parts we used the defaults from the brief (see below).

## 1. Versions

| | Class | Brief default | **Used** |
|---|---|---|---|
| Java | 21 | 21 | **21** |
| Spring Boot | 4.1.2 (Session 3), **4.2.0** (Session 4, `loanapi`) | 3.5.x | **4.2.0** |
| Spring Cloud | **2026.0.0** (`loanapi`) | 2025.0.x | **2026.0.0** |
| OpenFeign | spring-cloud-starter-openfeign 5.1.0 | - | 5.1.0 (from the BOM) |
| Gateway | spring-cloud-starter-gateway-server-webmvc 5.1.0 | reactive gateway | **gateway-server-webmvc 5.1.0** |

start.spring.io confirms the pair: Spring Cloud 2026.0.x supports Spring Boot `>=4.2.0-M1 and <4.3.0-M1`.
Spring Boot 4 uses the new modular starters, as in the class poms:
`spring-boot-starter-webmvc`, `spring-boot-h2console`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`...

## 2. JSON error format (Session 3)

The class `ErrorResponse` has exactly these fields:

```json
{ "status": 400, "message": "Validation failed", "errors": { "title": "Title is required" } }
```

- `status` (int), `message` (String), `errors` (Map field -> message, filled for validation errors)
- messages used: `"Validation failed"` (400), `"Malformed JSON request"` (400), the exception message for 404/409.

**Adaptation:** we keep the class field names (`status`, `message`, **`errors`**, not `validationErrors`)
and add the extra fields the brief asked for (`timestamp`, `error`, `path`), so the format is the class
format plus useful context. `errors` only appears when there are field errors (`@JsonInclude(NON_EMPTY)`).

```json
{
  "timestamp": "2026-12-18T17:42:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/products",
  "errors": { "price": "must be greater than 0" }
}
```

## 3. Layers and style (Sessions 2-3)

- Packages `controller`, `service`, `repository`, `dto`, `model`, `exception`, `config` (`DataInitializer`).
- Constructor injection, no Lombok.
- Controller returns DTOs; `POST` returns `201` with `ResponseEntity.status(HttpStatus.CREATED)`, `DELETE` returns `204`.
- `@Valid @RequestBody`, validation messages on the DTO.
- H2 in memory, `spring.h2.console.enabled=true`, `spring.h2.console.path=/h2-console`, one database per app
  (`jdbc:h2:mem:bookdb`, `jdbc:h2:mem:loandb`).

**Adaptation:** the brief adds a `mapper` package and `service` interface + `impl`; we kept those
(they don't contradict the class). The JPA package is called `entity` as the brief asks (class: `model`).
Sample data is loaded by a `DataInitializer` (`CommandLineRunner`) like in class.

## 4. OpenFeign (Session 4, `loanapi`)

```java
@SpringBootApplication
@EnableFeignClients
public class LoanapiApplication { ... }

@FeignClient(name = "book-service", url = "${book-service.url}")
public interface BookClient {
    @GetMapping("/api/books/{id}")
    BookInfo getBook(@PathVariable("id") Long id);
}
```

- the remote DTO lives in the `client` package (`BookInfo`)
- the service catches `FeignException.NotFound` and throws `ResourceNotFoundException`
- any other `FeignException` goes to the `GlobalExceptionHandler`, which answers **503** "Book service is not available".

**Adaptation:** same style (`client` package, `@FeignClient(name=..., url="${...}")`, `@PathVariable("id")`).
As the brief asks, the mapping is done in the service layer so each message names the service
(`"product-service is unavailable"`), and the class-style `FeignException -> 503` handler is kept in the
`GlobalExceptionHandler` as a safety net.

## 5. Gateway (Session 5)

Only the dependency was found: **Spring Cloud Gateway Server WebMVC** (servlet based, not WebFlux).
**Adaptation:** the gateway uses `spring-cloud-starter-gateway-server-webmvc`, routes in `application.yml`
under `spring.cloud.gateway.server.webmvc.routes`. Because it is servlet based, the 503 for a stopped
service is produced by a `@RestControllerAdvice` (instead of a reactive `ErrorWebExceptionHandler`), in the
same JSON error format.

## 6. Dockerfile (Session 5)

No class Dockerfile was found, so we use the brief's default: multi-stage build
(`maven:3.9-eclipse-temurin-21` to build, `eclipse-temurin:21-jre` to run), `curl` for the healthcheck,
`EXPOSE` of the service port. Commands from `Lab1_Docker.pdf` (`docker ps`, `docker logs NAME`,
`docker stop NAME`) are used in the demo script.
