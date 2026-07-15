package com.multica.login.api;

import com.multica.login.config.AuthProperties;
import com.multica.login.service.CaptchaService;
import com.multica.login.service.ClientIpResolver;
import com.multica.login.service.LoginAttemptGuard;
import com.multica.login.service.LoginService;
import com.multica.login.service.SessionService;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final CaptchaService captchas;
    private final LoginService loginService;
    private final SessionService sessions;
    private final AuthProperties properties;
    private final LoginAttemptGuard attemptGuard;
    private final ClientIpResolver clientIpResolver;
    public AuthController(CaptchaService captchas, LoginService loginService, SessionService sessions, AuthProperties properties,
                          LoginAttemptGuard attemptGuard, ClientIpResolver clientIpResolver) {
        this.captchas = captchas; this.loginService = loginService; this.sessions = sessions; this.properties = properties;
        this.attemptGuard = attemptGuard; this.clientIpResolver = clientIpResolver;
    }
    @PostMapping("/captchas")
    public ApiEnvelope<CaptchaResponse> createCaptcha(HttpServletRequest request) {
        String requestId = requestId(request);
        attemptGuard.verifyCaptchaRequestAllowed(clientIpResolver.resolve(request));
        return ApiEnvelope.ok(requestId, captchas.create());
    }
    @PostMapping("/captchas/{captchaId}/refresh")
    public ApiEnvelope<CaptchaResponse> refreshCaptcha(@PathVariable String captchaId, HttpServletRequest request) {
        String requestId = requestId(request);
        attemptGuard.verifyCaptchaRequestAllowed(clientIpResolver.resolve(request));
        return ApiEnvelope.ok(requestId, captchas.refresh(captchaId));
    }
    @PostMapping("/login")
    public ResponseEntity<ApiEnvelope<LoginResponse>> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        request.setAttribute("requestId", body.getRequestId());
        String traceId = request.getHeader("X-Trace-Id");
        String clientIp = clientIpResolver.resolve(request);
        LoginService.LoginOutcome outcome = loginService.login(body, clientIp, request.getHeader("User-Agent"),
                traceId == null || traceId.isBlank() ? body.getRequestId() : traceId);
        ResponseCookie cookie = ResponseCookie.from("sid", outcome.getSessionToken()).httpOnly(true).secure(true)
                .sameSite("Lax").path("/").maxAge(properties.getSessionTtlSeconds()).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiEnvelope.ok(body.getRequestId(), outcome.getResponse()));
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        javax.servlet.http.Cookie cookie = WebUtils.getCookie(request, "sid");
        sessions.invalidate(cookie == null ? null : cookie.getValue());
        ResponseCookie expired = ResponseCookie.from("sid", "").httpOnly(true).secure(true).sameSite("Lax")
                .path("/").maxAge(0).build();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, expired.toString()).build();
    }
    private String requestId(HttpServletRequest request) {
        String requestId = request.getHeader("X-Request-Id");
        return requestId == null || requestId.isBlank() ? java.util.UUID.randomUUID().toString() : requestId;
    }
}
