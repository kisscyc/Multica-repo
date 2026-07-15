# login backend

Spring Boot 2.7 / Java 11 implementation of the KIS-10 login contract.

## Run

The service deliberately has no embedded plaintext password or HMAC pepper. Configure a secret-manager supplied pepper and, only for local integration, a BCrypt password hash:

```bash
export AUTH_HMAC_PEPPER='replace-with-secret-manager-value'
export AUTH_BOOTSTRAP_USER_ID='operator01'
export AUTH_BOOTSTRAP_USER_DISPLAY_NAME='Operator'
export AUTH_BOOTSTRAP_PASSWORD_HASH='$2a$10$...'
mvn spring-boot:run
```

Production integrations must replace `InMemoryUserDirectory` with the existing user-center adapter and `ConcurrentHashMap` stores with Redis/MySQL implementations. The ports in `service/` keep this substitution local; no password, captcha code, SID or raw account/IP is logged.

`prod` is a deliberate startup blocker in this revision. It must stay blocked until (1) captcha consumption, request idempotency and rate limits use Redis atomic scripts with TTL, (2) account locking and audit use MySQL, and (3) `UserDirectory` delegates to the user center. This local implementation must not be deployed to a multi-instance production environment.

## Checks

```bash
mvn test
mvn package
```

The service exposes `POST /api/v1/auth/captchas`, `POST /api/v1/auth/captchas/{captchaId}/refresh`, `POST /api/v1/auth/login`, and `POST /api/v1/auth/logout`. Auth responses include `Cache-Control: no-store`; successful login sets a 8-hour `HttpOnly; Secure; SameSite=Lax` SID cookie.

## Limits and source IP

All thresholds are configuration properties: captcha TTL 120 seconds and 5 attempts; 30 captcha create/refresh requests/minute/IP; 60 login requests/minute/IP; 20 failed credentials/minute/IP; 5 failed credential checks/15 minutes/account then a 15-minute account lock. In-memory stores are suitable only for local development and deterministic tests, not the multi-instance production deployment described by KIS-10.

`X-Forwarded-For` is ignored by default. Set `AUTH_TRUSTED_PROXY_CIDRS` only to the CIDRs of gateways that overwrite that header; the service accepts the first forwarded address only when the direct peer matches that allow-list. This prevents a direct caller from forging its rate-limit or audit IP.
