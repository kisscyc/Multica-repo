package com.multica.login.api;

import java.util.Collections;
import java.util.Map;

public class ApiEnvelope<T> {
    private final String requestId;
    private final String code;
    private final String message;
    private final T data;
    private ApiEnvelope(String requestId, String code, String message, T data) {
        this.requestId = requestId; this.code = code; this.message = message; this.data = data;
    }
    public static <T> ApiEnvelope<T> ok(String requestId, T data) {
        return new ApiEnvelope<>(requestId, "OK", "success", data);
    }
    public static ApiEnvelope<Map<String, Long>> error(String requestId, ErrorCode code, Long retryAfterSeconds) {
        Map<String, Long> data = retryAfterSeconds == null ? Collections.emptyMap()
                : Collections.singletonMap("retryAfterSeconds", retryAfterSeconds);
        return new ApiEnvelope<>(requestId, code.name(), code.getMessage(), data);
    }
    public String getRequestId() { return requestId; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
    public T getData() { return data; }
}
