package com.multica.login.service;

import com.multica.login.config.AuthProperties;
import java.net.InetAddress;
import java.net.UnknownHostException;
import javax.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Uses a forwarded source address only when the TCP peer is an explicitly
 * configured proxy. Client-supplied forwarded headers are otherwise ignored.
 */
@Component
public class ClientIpResolver {
    private final AuthProperties properties;

    public ClientIpResolver(AuthProperties properties) { this.properties = properties; }

    public String resolve(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        if (!isTrustedProxy(peer)) { return peer; }
        String forwarded = request.getHeader(properties.getTrustedSourceIpHeader());
        if (forwarded == null || forwarded.isBlank()) { return peer; }
        String candidate = forwarded.split(",", 2)[0].trim();
        return isValidAddress(candidate) ? candidate : peer;
    }

    private boolean isTrustedProxy(String peer) {
        return properties.getTrustedProxyCidrs().stream().anyMatch(cidr -> matchesCidr(peer, cidr));
    }

    private boolean matchesCidr(String address, String cidr) {
        try {
            String[] parts = cidr.trim().split("/", 2);
            InetAddress network = InetAddress.getByName(parts[0]);
            InetAddress candidate = InetAddress.getByName(address);
            byte[] networkBytes = network.getAddress();
            byte[] candidateBytes = candidate.getAddress();
            if (networkBytes.length != candidateBytes.length) { return false; }
            int prefix = parts.length == 2 ? Integer.parseInt(parts[1]) : networkBytes.length * 8;
            if (prefix < 0 || prefix > networkBytes.length * 8) { return false; }
            int fullBytes = prefix / 8;
            int remainingBits = prefix % 8;
            for (int i = 0; i < fullBytes; i++) { if (networkBytes[i] != candidateBytes[i]) { return false; } }
            if (remainingBits == 0) { return true; }
            int mask = 0xFF << (8 - remainingBits);
            return (networkBytes[fullBytes] & mask) == (candidateBytes[fullBytes] & mask);
        } catch (UnknownHostException | NumberFormatException exception) { return false; }
    }

    private boolean isValidAddress(String address) {
        try { InetAddress.getByName(address); return true; }
        catch (UnknownHostException exception) { return false; }
    }
}
