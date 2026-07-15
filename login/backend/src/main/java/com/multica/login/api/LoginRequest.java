package com.multica.login.api;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class LoginRequest {
    @NotBlank @Size(min = 4, max = 64) private String account;
    @NotBlank @Size(min = 8, max = 128) private String password;
    @NotBlank @Size(min = 8, max = 128) private String captchaId;
    @NotBlank @Size(min = 4, max = 6) private String captchaCode;
    @NotNull private Boolean rememberMe;
    @NotBlank @Size(min = 8, max = 128) private String requestId;
    public String getAccount() { return account; }
    public void setAccount(String value) { account = value; }
    public String getPassword() { return password; }
    public void setPassword(String value) { password = value; }
    public String getCaptchaId() { return captchaId; }
    public void setCaptchaId(String value) { captchaId = value; }
    public String getCaptchaCode() { return captchaCode; }
    public void setCaptchaCode(String value) { captchaCode = value; }
    public Boolean getRememberMe() { return rememberMe; }
    public void setRememberMe(Boolean value) { rememberMe = value; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String value) { requestId = value; }
}
