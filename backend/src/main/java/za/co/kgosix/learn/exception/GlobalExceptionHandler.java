
package za.co.kgosix.learn.exception;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // OPTIMISTIC LOCKING CONFLICTS

    @ExceptionHandler({
            OptimisticLockingFailureException.class,
            OptimisticLockException.class
    })
    public ResponseEntity<Map<String, Object>> handleOptimisticLock(
            Exception exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "This record was updated by another request. "
                        + "Please refresh and try again.",
                request
        );
    }

    // USER AND ORGANISATION VALIDATION ERRORS

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        String message = exception.getMessage();

        if ("The selected organisation does not exist".equals(message)) {
            return buildErrorResponse(
                    HttpStatus.NOT_FOUND,
                    message,
                    request
            );
        }

        if ("An account with this email already exists".equals(message)) {
            return buildErrorResponse(
                    HttpStatus.CONFLICT,
                    message,
                    request
            );
        }

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request",
                request
        );
    }

    // CONSISTENT API ERROR RESPONSES

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request
    ) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("timestamp", OffsetDateTime.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);
        response.put("path", request.getRequestURI());

        return ResponseEntity
                .status(status)
                .body(response);
    }
}
