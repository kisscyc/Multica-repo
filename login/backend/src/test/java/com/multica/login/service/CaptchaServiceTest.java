package com.multica.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.multica.login.api.CaptchaResponse;
import com.multica.login.api.ErrorCode;
import com.multica.login.config.AuthProperties;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class CaptchaServiceTest {
    @Test
    void should_consumeChallengeOnce_when_CodeIsCorrect() {
        CaptchaService service = service(5);
        CaptchaResponse response = service.create("A7K9");

        assertEquals(null, service.consume(response.getCaptchaId(), "a7k9"));
        assertEquals(ErrorCode.AUTH_CAPTCHA_EXPIRED, service.consume(response.getCaptchaId(), "A7K9"));
    }

    @Test
    void should_expireChallenge_when_MaxAttemptsReached() {
        CaptchaService service = service(2);
        CaptchaResponse response = service.create("A7K9");

        assertEquals(ErrorCode.AUTH_CAPTCHA_INVALID, service.consume(response.getCaptchaId(), "XXXX"));
        assertEquals(ErrorCode.AUTH_CAPTCHA_INVALID, service.consume(response.getCaptchaId(), "YYYY"));
        assertEquals(ErrorCode.AUTH_CAPTCHA_EXPIRED, service.consume(response.getCaptchaId(), "A7K9"));
    }

    @Test
    void should_invalidateOldChallenge_when_Refreshed() {
        CaptchaService service = service(5);
        CaptchaResponse oldChallenge = service.create("A7K9");

        CaptchaResponse newChallenge = service.refresh(oldChallenge.getCaptchaId());

        assertEquals(ErrorCode.AUTH_CAPTCHA_EXPIRED, service.consume(oldChallenge.getCaptchaId(), "A7K9"));
        assertEquals(120, newChallenge.getExpiresInSeconds());
    }

    private CaptchaService service(int maxAttempts) {
        AuthProperties properties = properties();
        properties.setCaptchaMaxAttempts(maxAttempts);
        return new CaptchaService(properties, new CryptoService(properties), Clock.systemUTC());
    }

    static AuthProperties properties() {
        AuthProperties properties = new AuthProperties();
        properties.setHmacPepper("unit-test-pepper");
        return properties;
    }
}
