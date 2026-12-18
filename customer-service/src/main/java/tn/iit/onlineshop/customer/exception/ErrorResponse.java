package tn.iit.onlineshop.customer.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Common JSON error body, same in every service.
 * Field names status / message / errors come from the Session 3 ErrorResponse;
 * timestamp / error / path were added for context. "errors" only appears for validation errors.
 */
@JsonPropertyOrder({"timestamp", "status", "error", "message", "path", "errors"})
public record ErrorResponse(
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        Map<String, String> errors
) {
    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return of(status, message, path, null);
    }

    public static ErrorResponse of(HttpStatus status, String message, String path, Map<String, String> errors) {
        return new ErrorResponse(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), status.value(),
                status.getReasonPhrase(), message, path, errors);
    }
}
