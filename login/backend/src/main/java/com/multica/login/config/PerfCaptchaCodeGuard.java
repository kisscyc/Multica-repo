package com.multica.login.config;

import javax.annotation.PostConstruct;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/** Prevents the deterministic captcha data factory from being enabled outside an isolated perf profile. */
@Component
public class PerfCaptchaCodeGuard {
    private final AuthProperties properties;
    private final Environment environment;

    public PerfCaptchaCodeGuard(AuthProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @PostConstruct
    void validate() {
        if (properties.getPerfCaptchaCode() != null && !properties.getPerfCaptchaCode().isBlank()
                && !environment.acceptsProfiles(Profiles.of("perf"))) {
            throw new IllegalStateException("auth.perf-captcha-code may only be configured with the perf profile");
        }
    }
}
