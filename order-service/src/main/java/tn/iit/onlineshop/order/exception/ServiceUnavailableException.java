package tn.iit.onlineshop.order.exception;

/** A service we call (product-service or customer-service) is down or unreachable -> 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
