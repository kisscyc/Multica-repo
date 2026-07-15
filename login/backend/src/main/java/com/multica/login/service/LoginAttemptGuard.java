package com.multica.login.service;

import com.multica.login.api.ApiException;
import com.multica.login.api.ErrorCode;
import com.multica.login.config.AuthProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptGuard {
    private final AuthProperties properties;
    private final CryptoService crypto;
    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Instant>> ipRequests = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Instant>> accountFailures = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Instant>> ipFailures = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Instant>> captchaRequests = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> accountLocks = new ConcurrentHashMap<>();
    @Autowired
    public LoginAttemptGuard(AuthProperties properties, CryptoService crypto) { this(properties, crypto, Clock.systemUTC()); }
    LoginAttemptGuard(AuthProperties properties, CryptoService crypto, Clock clock) { this.properties = properties; this.crypto = crypto; this.clock = clock; }
    public void verifyAllowed(String account, String ip) {
        String accountKey = crypto.hmac(account.trim().toLowerCase());
        String ipKey = crypto.hmac(ip);
        Instant lockedUntil = accountLocks.get(accountKey);
        if (lockedUntil != null && lockedUntil.isAfter(clock.instant())) {
            throw new ApiException(ErrorCode.AUTH_ACCOUNT_LOCKED, secondsUntil(lockedUntil));
        }
        if (lockedUntil != null) { accountLocks.remove(accountKey, lockedUntil); }
        checkWindow(ipRequests, ipKey, 60, properties.getIpLoginLimitPerMinute(), ErrorCode.RATE_LIMITED);
    }
    public void verifyCaptchaRequestAllowed(String ip) {
        checkWindow(captchaRequests, crypto.hmac(ip), 60, properties.getCaptchaRequestLimitPerMinute(), ErrorCode.RATE_LIMITED);
    }
    public boolean recordCredentialFailure(String account, String ip) {
        String accountKey = crypto.hmac(account.trim().toLowerCase());
        String ipKey = crypto.hmac(ip);
        checkWindow(ipFailures, ipKey, 60, properties.getIpFailureLimitPerMinute(), ErrorCode.RATE_LIMITED);
        int failures = addToWindow(accountFailures, accountKey, properties.getAccountFailureWindowSeconds());
        if (failures >= properties.getAccountFailureLimit()) {
            accountLocks.put(accountKey, clock.instant().plusSeconds(properties.getAccountLockSeconds()));
            return true;
        }
        return false;
    }
    public void clearFailures(String account) { accountFailures.remove(crypto.hmac(account.trim().toLowerCase())); }
    private void checkWindow(ConcurrentHashMap<String, Deque<Instant>> windows, String key, long seconds, int limit, ErrorCode code) {
        int count = addToWindow(windows, key, seconds);
        if (count > limit) { throw new ApiException(code, seconds); }
    }
    private int addToWindow(ConcurrentHashMap<String, Deque<Instant>> windows, String key, long seconds) {
        Deque<Instant> events = windows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (events) {
            Instant cutoff = clock.instant().minusSeconds(seconds);
            while (!events.isEmpty() && events.peekFirst().isBefore(cutoff)) { events.removeFirst(); }
            events.addLast(clock.instant());
            return events.size();
        }
    }
    private long secondsUntil(Instant until) { return Math.max(1, until.getEpochSecond() - clock.instant().getEpochSecond()); }
}
