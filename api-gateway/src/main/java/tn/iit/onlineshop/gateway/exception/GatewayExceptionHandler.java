package tn.iit.onlineshop.gateway.exception;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpConnectTimeoutException;

/**
 * Errors produced by the gateway itself, in the same JSON format as the services.
 * Errors returned by a service (400, 404, 409...) are not exceptions here: the gateway forwards them as they are.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    /** The target service is stopped or unreachable (connection refused, unknown host, timeout). */
    @ExceptionHandler({ResourceAccessException.class, ConnectException.class, UnknownHostException.class,
            HttpConnectTimeoutException.class})
    public ResponseEntity<ErrorResponse> handleServiceDown(Exception ex, HttpServletRequest request) {
        String service = serviceFor(request.getRequestURI());
        log.warn("{} is unavailable: {}", service, ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, service + " is unavailable", request);
    }

    /** Unknown URL (no route), wrong method... keep Spring's status. */
    @ExceptionHandler({ServletException.class, ErrorResponseException.class})
    public ResponseEntity<ErrorResponse> handleSpringMvc(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            String detail = springError.getBody().getDetail();
            return build(status, detail != null ? detail : status.getReasonPhrase(), request);
        }
        return handleUnexpected(ex, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        // a connection error can also arrive wrapped in another exception
        if (causedByConnectionProblem(ex)) {
            return handleServiceDown(ex, request);
        }
        log.error("Unexpected gateway error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request);
    }

    /** /api/products/** -> product-service, /api/customers/** -> customer-service, /api/orders/** -> order-service. */
    static String serviceFor(String path) {
        if (path.startsWith("/api/products")) {
            return "product-service";
        }
        if (path.startsWith("/api/customers")) {
            return "customer-service";
        }
        if (path.startsWith("/api/orders")) {
            return "order-service";
        }
        return "target service";
    }

    private static boolean causedByConnectionProblem(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof ConnectException || t instanceof UnknownHostException
                    || t instanceof HttpConnectTimeoutException || t instanceof ResourceAccessException
                    || (t instanceof IOException && t.getMessage() != null
                        && t.getMessage().toLowerCase().contains("connection refused"))) {
                return true;
            }
        }
        return false;
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status, message, request.getRequestURI()));
    }
}
