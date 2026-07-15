package com.multica.login.api;

public class ApiException extends RuntimeException {
    private final ErrorCode code;
    private final Long retryAfterSeconds;
    public ApiException(ErrorCode code) { this(code, null); }
    public ApiException(ErrorCode code, Long retryAfterSeconds) {
        super(code.getMessage());
        this.code = code;
        this.retryAfterSeconds = retryAfterSeconds;
    }
    public ErrorCode getCode() { return code; }
    public Long getRetryAfterSeconds() { return retryAfterSeconds; }
}
