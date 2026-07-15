package com.multica.login.service;

import com.multica.login.config.AuthProperties;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class InMemoryUserDirectory implements UserDirectory {
    private final AuthProperties properties;
    public InMemoryUserDirectory(AuthProperties properties) { this.properties = properties; }
    @Override
    public Optional<UserAccount> findByAccount(String account) {
        if (properties.getBootstrapPasswordHash() == null || properties.getBootstrapPasswordHash().isBlank()) { return Optional.empty(); }
        String configured = properties.getBootstrapUserId();
        if (configured == null || configured.isBlank() || !configured.equalsIgnoreCase(account.trim())) { return Optional.empty(); }
        String displayName = properties.getBootstrapUserDisplayName();
        return Optional.of(new UserAccount(configured.toLowerCase(Locale.ROOT),
                displayName == null || displayName.isBlank() ? configured : displayName,
                properties.getBootstrapPasswordHash(), true));
    }
}
