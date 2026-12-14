package com.manhduc205.azaubarber.configs;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class ClientAddress {
    private final IpAddressMatcher proxy;

    public ClientAddress(@Value("${app.trusted-proxy}") String trustedProxy) {
        proxy = trustedProxy.isBlank() ? null : new IpAddressMatcher(trustedProxy);
    }

    public String hash(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        String realIp = request.getHeader("X-Real-IP");
        if (proxy != null && proxy.matches(ip) && realIp != null && realIp.matches("[a-fA-F0-9:.]{2,45}")) {
            ip = realIp;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(ip.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
