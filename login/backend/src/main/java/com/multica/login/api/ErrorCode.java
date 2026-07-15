package com.multica.login.api;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "请求参数不正确"),
    AUTH_CAPTCHA_INVALID(HttpStatus.BAD_REQUEST, "验证码错误"),
    AUTH_CAPTCHA_EXPIRED(HttpStatus.BAD_REQUEST, "验证码已过期，请刷新"),
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "账号或密码错误"),
    AUTH_ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "账号不可用，请联系管理员"),
    AUTH_REQUEST_IN_PROGRESS(HttpStatus.CONFLICT, "请求处理中"),
    AUTH_ACCOUNT_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "尝试次数过多，请稍后再试"),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试"),
    SYSTEM_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "系统繁忙，请稍后再试"),
    AUTH_DEPENDENCY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "登录服务暂不可用");
    private final HttpStatus status;
    private final String message;
    ErrorCode(HttpStatus status, String message) { this.status = status; this.message = message; }
    public HttpStatus getStatus() { return status; }
    public String getMessage() { return message; }
}
