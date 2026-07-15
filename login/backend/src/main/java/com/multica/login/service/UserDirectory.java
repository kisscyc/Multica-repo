package com.multica.login.service;

import java.util.Optional;

public interface UserDirectory {
    Optional<UserAccount> findByAccount(String account);
    class UserAccount {
        private final String id; private final String displayName; private final String passwordHash; private final boolean enabled;
        public UserAccount(String id, String displayName, String passwordHash, boolean enabled) {
            this.id = id; this.displayName = displayName; this.passwordHash = passwordHash; this.enabled = enabled;
        }
        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
        public String getPasswordHash() { return passwordHash; }
        public boolean isEnabled() { return enabled; }
    }
}
