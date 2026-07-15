package com.multica.login.api;

public class LoginResponse {
    private final String credentialType = "cookie";
    private final int expiresInSeconds;
    private final UserResponse user;
    public LoginResponse(int expiresInSeconds, UserResponse user) { this.expiresInSeconds = expiresInSeconds; this.user = user; }
    public String getCredentialType() { return credentialType; }
    public int getExpiresInSeconds() { return expiresInSeconds; }
    public UserResponse getUser() { return user; }
    public static class UserResponse {
        private final String id;
        private final String displayName;
        public UserResponse(String id, String displayName) { this.id = id; this.displayName = displayName; }
        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
    }
}
