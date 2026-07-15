package com.multica.login.service;

import com.multica.login.config.AuthProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class CryptoService {
    private final byte[] pepper;
    public CryptoService(AuthProperties properties) { this.pepper = properties.getHmacPepper().getBytes(StandardCharsets.UTF_8); }
    public byte[] hmacBytes(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException("unable to calculate HMAC", exception);
        }
    }
    public String hmac(String value) { return hex(hmacBytes(value)); }
    public boolean hmacMatches(String value, byte[] expected) { return MessageDigest.isEqual(hmacBytes(value), expected); }
    public String sha256(String value) {
        try { return hex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception exception) { throw new IllegalStateException("unable to hash value", exception); }
    }
    private String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) { result.append(String.format("%02x", value)); }
        return result.toString();
    }
}
