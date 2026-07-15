package com.multica.login.config;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "auth")
public class AuthProperties {
    @NotBlank private String hmacPepper;
    @Min(1) private int captchaTtlSeconds = 120;
    @Min(1) private int captchaMaxAttempts = 5;
    @Min(1) private int accountFailureLimit = 5;
    @Min(1) private int accountFailureWindowSeconds = 900;
    @Min(1) private int accountLockSeconds = 900;
    @Min(1) private int ipLoginLimitPerMinute = 60;
    @Min(1) private int ipFailureLimitPerMinute = 20;
    @Min(1) private int captchaRequestLimitPerMinute = 30;
    @Min(1) private int sessionTtlSeconds = 28800;
    private String trustedSourceIpHeader = "X-Forwarded-For";
    private List<String> trustedProxyCidrs = new ArrayList<>();
    private String perfCaptchaCode;
    private String bootstrapUserId;
    private String bootstrapUserDisplayName;
    private String bootstrapPasswordHash;
    public String getHmacPepper() { return hmacPepper; }
    public void setHmacPepper(String value) { this.hmacPepper = value; }
    public int getCaptchaTtlSeconds() { return captchaTtlSeconds; }
    public void setCaptchaTtlSeconds(int value) { this.captchaTtlSeconds = value; }
    public int getCaptchaMaxAttempts() { return captchaMaxAttempts; }
    public void setCaptchaMaxAttempts(int value) { this.captchaMaxAttempts = value; }
    public int getAccountFailureLimit() { return accountFailureLimit; }
    public void setAccountFailureLimit(int value) { this.accountFailureLimit = value; }
    public int getAccountFailureWindowSeconds() { return accountFailureWindowSeconds; }
    public void setAccountFailureWindowSeconds(int value) { this.accountFailureWindowSeconds = value; }
    public int getAccountLockSeconds() { return accountLockSeconds; }
    public void setAccountLockSeconds(int value) { this.accountLockSeconds = value; }
    public int getIpLoginLimitPerMinute() { return ipLoginLimitPerMinute; }
    public void setIpLoginLimitPerMinute(int value) { this.ipLoginLimitPerMinute = value; }
    public int getIpFailureLimitPerMinute() { return ipFailureLimitPerMinute; }
    public void setIpFailureLimitPerMinute(int value) { this.ipFailureLimitPerMinute = value; }
    public int getCaptchaRequestLimitPerMinute() { return captchaRequestLimitPerMinute; }
    public void setCaptchaRequestLimitPerMinute(int value) { this.captchaRequestLimitPerMinute = value; }
    public int getSessionTtlSeconds() { return sessionTtlSeconds; }
    public void setSessionTtlSeconds(int value) { this.sessionTtlSeconds = value; }
    public String getTrustedSourceIpHeader() { return trustedSourceIpHeader; }
    public void setTrustedSourceIpHeader(String value) { this.trustedSourceIpHeader = value; }
    public List<String> getTrustedProxyCidrs() { return trustedProxyCidrs; }
    public void setTrustedProxyCidrs(List<String> value) { this.trustedProxyCidrs = value == null ? new ArrayList<>() : new ArrayList<>(value); }
    public String getPerfCaptchaCode() { return perfCaptchaCode; }
    public void setPerfCaptchaCode(String value) { this.perfCaptchaCode = value; }
    public String getBootstrapUserId() { return bootstrapUserId; }
    public void setBootstrapUserId(String value) { this.bootstrapUserId = value; }
    public String getBootstrapUserDisplayName() { return bootstrapUserDisplayName; }
    public void setBootstrapUserDisplayName(String value) { this.bootstrapUserDisplayName = value; }
    public String getBootstrapPasswordHash() { return bootstrapPasswordHash; }
    public void setBootstrapPasswordHash(String value) { this.bootstrapPasswordHash = value; }
}
