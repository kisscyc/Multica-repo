package com.multica.login.config;

import javax.annotation.PostConstruct;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Blocks accidental use of the local in-memory authentication implementation in production. */
@Component
@Profile("prod")
public class ProductionProfileGuard {
    @PostConstruct
    void blockStartup() {
        throw new IllegalStateException("Production login deployment is blocked until Redis atomic stores, MySQL audit/locking, and a UserDirectory adapter are configured.");
    }
}
