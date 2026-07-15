package com.multica.login.service;

import com.multica.login.config.AuthProperties;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class SessionService {
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, SessionRecord> sessions = new ConcurrentHashMap<>();
    private final CryptoService crypto;
    private final AuthProperties properties;
    public SessionService(CryptoService crypto, AuthProperties properties) { this.crypto = crypto; this.properties = properties; }
    public String create(String userId) {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(crypto.sha256(token), new SessionRecord(userId, Instant.now().plusSeconds(properties.getSessionTtlSeconds())));
        return token;
    }
    public void invalidate(String token) { if (token != null && !token.isBlank()) { sessions.remove(crypto.sha256(token)); } }
    private static final class SessionRecord {
        private final String userId;
        private final Instant expiresAt;
        private SessionRecord(String userId, Instant expiresAt) { this.userId = userId; this.expiresAt = expiresAt; }
    }
}
