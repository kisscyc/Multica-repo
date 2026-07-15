package com.multica.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.multica.login.config.AuthProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {
    @Test
    void should_ignoreForwardedHeader_when_PeerIsNotTrustedProxy() {
        AuthProperties properties = CaptchaServiceTest.properties();
        properties.setTrustedProxyCidrs(List.of("10.0.0.0/8"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.20");
        request.addHeader("X-Forwarded-For", "203.0.113.8");

        assertEquals("198.51.100.20", new ClientIpResolver(properties).resolve(request));
    }

    @Test
    void should_useForwardedHeader_when_PeerIsTrustedProxy() {
        AuthProperties properties = CaptchaServiceTest.properties();
        properties.setTrustedProxyCidrs(List.of("10.0.0.0/8"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.1.2.3");
        request.addHeader("X-Forwarded-For", "203.0.113.8, 10.1.2.3");

        assertEquals("203.0.113.8", new ClientIpResolver(properties).resolve(request));
    }
}
