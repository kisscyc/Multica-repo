package com.multica.login.api;

import javax.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiEnvelope<java.util.Map<String, Long>>> handleApi(ApiException exception,
            HttpServletRequest request) {
        ErrorCode code = exception.getCode();
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(code.getStatus());
        if (exception.getRetryAfterSeconds() != null) {
            builder.header("Retry-After", String.valueOf(exception.getRetryAfterSeconds()));
        }
        return builder.body(ApiEnvelope.error(requestId(request), code, exception.getRetryAfterSeconds()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiEnvelope<java.util.Map<String, Long>>> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiEnvelope.error(requestId(request), ErrorCode.VALIDATION_ERROR, null));
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiEnvelope<java.util.Map<String, Long>>> handleUnexpected(Exception exception,
            HttpServletRequest request) {
        log.error("auth_unexpected_error requestId={}", requestId(request), exception);
        return ResponseEntity.status(ErrorCode.SYSTEM_ERROR.getStatus())
                .body(ApiEnvelope.error(requestId(request), ErrorCode.SYSTEM_ERROR, null));
    }
    private String requestId(HttpServletRequest request) {
        Object value = request.getAttribute("requestId");
        return value == null ? "unknown" : value.toString();
    }
}
