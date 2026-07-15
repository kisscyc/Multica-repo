package com.multica.login.service;

import com.multica.login.api.ApiException;
import com.multica.login.api.ErrorCode;
import com.multica.login.api.LoginRequest;
import com.multica.login.api.LoginResponse;
import com.multica.login.config.AuthProperties;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {
    // BCrypt of an arbitrary non-production value. It equalizes the unknown-account code path.
    private static final String DUMMY_PASSWORD_HASH = "$2a$10$7EqJtq98hPqEX7fNZaFWoOHi9D3J1wv9/P50MuE5bcyuC1o9kxkw2";
    private final CaptchaService captchas;
    private final LoginAttemptGuard guard;
    private final UserDirectory users;
    private final SessionService sessions;
    private final IdempotencyService idempotency;
    private final AuditService audit;
    private final AuthProperties properties;
    private final CryptoService crypto;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    public LoginService(CaptchaService captchas, LoginAttemptGuard guard, UserDirectory users, SessionService sessions,
                        IdempotencyService idempotency, AuditService audit, AuthProperties properties, CryptoService crypto) {
        this.captchas = captchas; this.guard = guard; this.users = users; this.sessions = sessions;
        this.idempotency = idempotency; this.audit = audit; this.properties = properties; this.crypto = crypto;
    }
    public LoginOutcome login(LoginRequest request, String ip, String userAgent, String traceId) {
        if (Boolean.TRUE.equals(request.getRememberMe())) { throw new ApiException(ErrorCode.VALIDATION_ERROR); }
        return idempotency.execute(request.getRequestId(), requestFingerprint(request, ip, userAgent), () -> authenticate(request, ip, traceId));
    }
    public LoginOutcome login(LoginRequest request, String ip, String traceId) {
        return login(request, ip, "", traceId);
    }
    private LoginOutcome authenticate(LoginRequest request, String ip, String traceId) {
        long started = System.nanoTime();
        String account = request.getAccount().trim();
        try {
            guard.verifyAllowed(account, ip);
            ErrorCode captchaError = captchas.consume(request.getCaptchaId(), request.getCaptchaCode());
            if (captchaError != null) { throw new ApiException(captchaError); }
            Optional<UserDirectory.UserAccount> user = users.findByAccount(account);
            String passwordHash = user.map(UserDirectory.UserAccount::getPasswordHash).orElse(DUMMY_PASSWORD_HASH);
            boolean passwordMatches = passwordEncoder.matches(request.getPassword(), passwordHash);
            if (user.isEmpty() || !passwordMatches) {
                boolean locked = guard.recordCredentialFailure(account, ip);
                throw new ApiException(locked ? ErrorCode.AUTH_ACCOUNT_LOCKED : ErrorCode.AUTH_INVALID_CREDENTIALS,
                        locked ? (long) properties.getAccountLockSeconds() : null);
            }
            if (!user.get().isEnabled()) { throw new ApiException(ErrorCode.AUTH_ACCOUNT_DISABLED); }
            guard.clearFailures(account);
            UserDirectory.UserAccount accountUser = user.get();
            String sid = sessions.create(accountUser.getId());
            LoginResponse response = new LoginResponse(properties.getSessionTtlSeconds(),
                    new LoginResponse.UserResponse(accountUser.getId(), accountUser.getDisplayName()));
            audit.record(request.getRequestId(), traceId, account, ip, "OK", elapsedMs(started));
            return new LoginOutcome(response, sid);
        } catch (ApiException exception) {
            audit.record(request.getRequestId(), traceId, account, ip, exception.getCode().name(), elapsedMs(started));
            throw exception;
        }
    }
    private long elapsedMs(long started) { return (System.nanoTime() - started) / 1_000_000; }
    private String requestFingerprint(LoginRequest request, String ip, String userAgent) {
        String accountHash = crypto.hmac(request.getAccount().trim().toLowerCase(java.util.Locale.ROOT));
        String captchaCodeHash = crypto.hmac(request.getCaptchaCode().toUpperCase(java.util.Locale.ROOT));
        String passwordHash = crypto.hmac(request.getPassword());
        String agentHash = crypto.hmac(userAgent == null ? "" : userAgent);
        String rememberMe = Boolean.TRUE.equals(request.getRememberMe()) ? "true" : "false";
        return crypto.hmac(canonicalPayload(accountHash, request.getCaptchaId(), captchaCodeHash, passwordHash,
                rememberMe, ip == null ? "" : ip, agentHash));
    }
    private String canonicalPayload(String accountHash, String captchaId, String captchaCodeHash, String passwordHash,
                                    String rememberMe, String ip, String agentHash) {
        return field("account", accountHash) + field("captchaId", captchaId) + field("captchaCode", captchaCodeHash)
                + field("password", passwordHash) + field("rememberMe", rememberMe) + field("ip", ip)
                + field("userAgent", agentHash);
    }
    private String field(String name, String value) {
        return name + ':' + value.length() + ':' + value + '|';
    }
    public static final class LoginOutcome {
        private final LoginResponse response; private final String sessionToken;
        private LoginOutcome(LoginResponse response, String sessionToken) { this.response = response; this.sessionToken = sessionToken; }
        public LoginResponse getResponse() { return response; }
        public String getSessionToken() { return sessionToken; }
    }
}
