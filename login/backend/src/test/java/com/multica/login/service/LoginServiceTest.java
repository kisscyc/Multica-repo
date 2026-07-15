package com.multica.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.multica.login.api.ApiException;
import com.multica.login.api.CaptchaResponse;
import com.multica.login.api.ErrorCode;
import com.multica.login.api.LoginRequest;
import com.multica.login.config.AuthProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class LoginServiceTest {
    @Test
    void should_returnCookieCredential_when_RequestIsValid() {
        Fixture fixture = new Fixture(true);
        CaptchaResponse captcha = fixture.captchas.create("A7K9");

        LoginService.LoginOutcome outcome = fixture.service.login(request(captcha.getCaptchaId(), "A7K9", "password123", "req-0001"), "127.0.0.1", "trace-0001");

        assertEquals("cookie", outcome.getResponse().getCredentialType());
        assertEquals("operator01", outcome.getResponse().getUser().getId());
        assertEquals(28800, outcome.getResponse().getExpiresInSeconds());
    }

    @Test
    void should_returnGenericCredentialError_when_PasswordIsInvalid() {
        Fixture fixture = new Fixture(true);
        CaptchaResponse captcha = fixture.captchas.create("A7K9");

        ApiException error = assertThrows(ApiException.class,
                () -> fixture.service.login(request(captcha.getCaptchaId(), "A7K9", "incorrect123", "req-0002"), "127.0.0.1", "trace-0002"));

        assertEquals(ErrorCode.AUTH_INVALID_CREDENTIALS, error.getCode());
    }

    @Test
    void should_returnDisabledOnlyAfterPasswordVerification_when_AccountDisabled() {
        Fixture fixture = new Fixture(false);
        CaptchaResponse captcha = fixture.captchas.create("A7K9");

        ApiException error = assertThrows(ApiException.class,
                () -> fixture.service.login(request(captcha.getCaptchaId(), "A7K9", "password123", "req-0003"), "127.0.0.1", "trace-0003"));

        assertEquals(ErrorCode.AUTH_ACCOUNT_DISABLED, error.getCode());
    }

    @Test
    void should_lockAccount_when_FailureThresholdReached() {
        Fixture fixture = new Fixture(true);
        ApiException lastError = null;
        for (int attempt = 0; attempt < 5; attempt++) {
            CaptchaResponse captcha = fixture.captchas.create("A7K9");
            String requestId = "req-lock-" + attempt;
            lastError = assertThrows(ApiException.class,
                    () -> fixture.service.login(request(captcha.getCaptchaId(), "A7K9", "incorrect123", requestId), "127.0.0.1", "trace-lock"));
        }
        assertEquals(ErrorCode.AUTH_ACCOUNT_LOCKED, lastError.getCode());
    }

    private static LoginRequest request(String captchaId, String captchaCode, String password, String requestId) {
        LoginRequest request = new LoginRequest();
        request.setAccount("operator01"); request.setPassword(password); request.setCaptchaId(captchaId);
        request.setCaptchaCode(captchaCode); request.setRememberMe(false); request.setRequestId(requestId);
        return request;
    }

    private static final class Fixture {
        private final CaptchaService captchas;
        private final LoginService service;
        private Fixture(boolean enabled) {
            AuthProperties properties = CaptchaServiceTest.properties();
            CryptoService crypto = new CryptoService(properties);
            this.captchas = new CaptchaService(properties, crypto, Clock.systemUTC());
            LoginAttemptGuard guard = new LoginAttemptGuard(properties, crypto, Clock.systemUTC());
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            UserDirectory users = account -> Optional.of(new UserDirectory.UserAccount("operator01", "Operator",
                    encoder.encode("password123"), enabled));
            this.service = new LoginService(captchas, guard, users, new SessionService(crypto, properties),
                    new IdempotencyService(), new AuditService(crypto, new SimpleMeterRegistry()), properties);
        }
    }
}
