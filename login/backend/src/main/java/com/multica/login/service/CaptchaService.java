package com.multica.login.service;

import com.multica.login.api.CaptchaResponse;
import com.multica.login.api.ErrorCode;
import com.multica.login.config.AuthProperties;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CaptchaService {
    private static final char[] CAPTCHA_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private final ConcurrentHashMap<String, Challenge> challenges = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final AuthProperties properties;
    private final CryptoService crypto;
    private final Clock clock;

    @Autowired
    public CaptchaService(AuthProperties properties, CryptoService crypto) { this(properties, crypto, Clock.systemUTC()); }
    CaptchaService(AuthProperties properties, CryptoService crypto, Clock clock) {
        this.properties = properties; this.crypto = crypto; this.clock = clock;
    }
    public CaptchaResponse create() { return create(perfCodeOrRandomCode()); }
    CaptchaResponse create(String code) {
        purgeExpiredChallenges();
        String id = "cpt_" + UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = clock.instant().plusSeconds(properties.getCaptchaTtlSeconds());
        challenges.put(id, new Challenge(crypto.hmacBytes(code.toUpperCase()), expiresAt));
        return new CaptchaResponse(id, renderPng(code), properties.getCaptchaTtlSeconds());
    }
    public CaptchaResponse refresh(String id) { challenges.remove(id); return create(); }
    public ErrorCode consume(String id, String code) {
        Challenge challenge = challenges.get(id);
        if (challenge == null) { return ErrorCode.AUTH_CAPTCHA_EXPIRED; }
        synchronized (challenge) {
            if (clock.instant().isAfter(challenge.expiresAt) || challenges.get(id) != challenge) {
                challenges.remove(id, challenge); return ErrorCode.AUTH_CAPTCHA_EXPIRED;
            }
            if (crypto.hmacMatches(code.toUpperCase(), challenge.codeHmac)) {
                challenges.remove(id, challenge); return null;
            }
            challenge.attempts++;
            if (challenge.attempts >= properties.getCaptchaMaxAttempts()) { challenges.remove(id, challenge); }
            return ErrorCode.AUTH_CAPTCHA_INVALID;
        }
    }
    private String nextCode() {
        StringBuilder code = new StringBuilder(4);
        for (int i = 0; i < 4; i++) { code.append(CAPTCHA_ALPHABET[random.nextInt(CAPTCHA_ALPHABET.length)]); }
        return code.toString();
    }
    private String perfCodeOrRandomCode() {
        String fixed = properties.getPerfCaptchaCode();
        return fixed == null || fixed.isBlank() ? nextCode() : fixed;
    }
    private void purgeExpiredChallenges() {
        Instant now = clock.instant();
        challenges.entrySet().removeIf(entry -> !entry.getValue().expiresAt.isAfter(now));
    }
    private String renderPng(String code) {
        try {
            BufferedImage image = new BufferedImage(112, 40, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setColor(new Color(238, 242, 247)); graphics.fillRect(0, 0, 112, 40);
            graphics.setFont(new Font("SansSerif", Font.BOLD, 23)); graphics.setColor(new Color(31, 35, 41));
            graphics.drawString(code, 18, 28); graphics.dispose();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception exception) { throw new IllegalStateException("unable to render captcha", exception); }
    }
    private static final class Challenge {
        private final byte[] codeHmac; private final Instant expiresAt; private int attempts;
        private Challenge(byte[] codeHmac, Instant expiresAt) { this.codeHmac = codeHmac; this.expiresAt = expiresAt; }
    }
}
