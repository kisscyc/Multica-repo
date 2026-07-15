package com.multica.login.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final CryptoService crypto;
    private final MeterRegistry meters;
    public AuditService(CryptoService crypto, MeterRegistry meters) { this.crypto = crypto; this.meters = meters; }
    public void record(String requestId, String traceId, String account, String ip, String resultCode, long latencyMs) {
        String accountHash = crypto.hmac(account.trim().toLowerCase());
        String ipHash = crypto.hmac(ip);
        meters.counter("login_attempts_total", "result", resultCode).increment();
        log.info("login_audit requestId={} traceId={} resultCode={} latencyMs={} accountHash={} ipHash={}",
                requestId, traceId, resultCode, latencyMs, accountHash, ipHash);
    }
}
