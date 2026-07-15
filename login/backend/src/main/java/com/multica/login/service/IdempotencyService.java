package com.multica.login.service;

import com.multica.login.api.ApiException;
import com.multica.login.api.ErrorCode;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

@Service
public class IdempotencyService {
    private static final long TTL_SECONDS = 120;
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    public <T> T execute(String requestId, String fingerprint, Supplier<T> action) {
        Entry existing = entries.putIfAbsent(requestId, new Entry(fingerprint));
        if (existing != null) {
            if (!existing.fingerprint.equals(fingerprint)) { throw new ApiException(ErrorCode.VALIDATION_ERROR); }
            if (existing.completed && existing.completedAt.isBefore(Instant.now().minusSeconds(TTL_SECONDS))) {
                entries.remove(requestId, existing);
                return execute(requestId, fingerprint, action);
            }
            if (!existing.completed) { throw new ApiException(ErrorCode.AUTH_REQUEST_IN_PROGRESS); }
            @SuppressWarnings("unchecked") T value = (T) existing.value;
            return value;
        }
        Entry entry = entries.get(requestId);
        try {
            T result = action.get(); entry.value = result; entry.completed = true; entry.completedAt = Instant.now(); return result;
        } catch (RuntimeException exception) { entries.remove(requestId, entry); throw exception; }
    }
    private static final class Entry {
        private final String fingerprint; private volatile Object value; private volatile boolean completed; private volatile Instant completedAt;
        private Entry(String fingerprint) { this.fingerprint = fingerprint; }
    }
}
