package com.multica.login.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.multica.login.api.ApiException;
import com.multica.login.api.ErrorCode;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class IdempotencyServiceTest {
    @Test
    void should_returnInProgressForConcurrentSameFingerprintRequest() throws Exception {
        IdempotencyService service = new IdempotencyService();
        CountDownLatch actionStarted = new CountDownLatch(1);
        CountDownLatch releaseAction = new CountDownLatch(1);
        Thread first = new Thread(() -> service.execute("req-concurrent", "fingerprint", () -> {
            actionStarted.countDown();
            try { releaseAction.await(2, TimeUnit.SECONDS); } catch (InterruptedException exception) { Thread.currentThread().interrupt(); }
            return "ok";
        }));
        first.start();
        actionStarted.await(1, TimeUnit.SECONDS);

        ApiException error = assertThrows(ApiException.class,
                () -> service.execute("req-concurrent", "fingerprint", () -> "unexpected"));
        releaseAction.countDown();
        first.join(1000);

        assertEquals(ErrorCode.AUTH_REQUEST_IN_PROGRESS, error.getCode());
    }

    @Test
    void should_rejectCompletedReplayWithDifferentFingerprint() {
        IdempotencyService service = new IdempotencyService();
        assertEquals("result", service.execute("req-replay", "first", () -> "result"));

        ApiException error = assertThrows(ApiException.class,
                () -> service.execute("req-replay", "second", () -> "unexpected"));

        assertEquals(ErrorCode.VALIDATION_ERROR, error.getCode());
    }
}
