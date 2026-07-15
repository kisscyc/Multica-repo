package com.multica.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.multica.login.api.ApiException;
import com.multica.login.api.ErrorCode;
import com.multica.login.config.AuthProperties;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class LoginAttemptGuardTest {
    @Test
    void should_rateLimitCaptchaCreateByIp_when_LimitExceeded() {
        AuthProperties properties = CaptchaServiceTest.properties();
        properties.setCaptchaRequestLimitPerMinute(1);
        LoginAttemptGuard guard = new LoginAttemptGuard(properties, new CryptoService(properties), Clock.systemUTC());
        guard.verifyCaptchaRequestAllowed("192.0.2.10");

        ApiException error = assertThrows(ApiException.class, () -> guard.verifyCaptchaRequestAllowed("192.0.2.10"));

        assertEquals(ErrorCode.RATE_LIMITED, error.getCode());
    }
}
