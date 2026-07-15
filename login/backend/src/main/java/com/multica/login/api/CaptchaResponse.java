package com.multica.login.api;

public class CaptchaResponse {
    private final String captchaId;
    private final String imageData;
    private final int expiresInSeconds;
    public CaptchaResponse(String captchaId, String imageData, int expiresInSeconds) {
        this.captchaId = captchaId; this.imageData = imageData; this.expiresInSeconds = expiresInSeconds;
    }
    public String getCaptchaId() { return captchaId; }
    public String getImageData() { return imageData; }
    public int getExpiresInSeconds() { return expiresInSeconds; }
}
