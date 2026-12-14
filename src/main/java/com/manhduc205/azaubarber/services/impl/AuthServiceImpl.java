package com.manhduc205.azaubarber.services.impl;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.manhduc205.azaubarber.exceptions.ApiException;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.TokenResponse;
import com.manhduc205.azaubarber.repositories.ShopOwnerRepository;
import com.manhduc205.azaubarber.services.AuthService;
import com.manhduc205.azaubarber.services.RequestLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import com.manhduc205.azaubarber.repositories.DeviceTokenRepository;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final DeviceTokenRepository devices;
    private final Clock clock;
    private final ShopOwnerRepository owners;
    private final RequestLimiter limiter;
    private final SecureRandom random = new SecureRandom();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(11);
    private final Cache<String, Session> sessions = Caffeine.newBuilder()
            .maximumSize(1000).expireAfterWrite(Duration.ofHours(8)).build();

    private record Session(String phone, Long revision) {}

    @Override
    public TokenResponse login(LoginRequest request, String ip) {
        String key = "admin:" + ip;
        limiter.check(key, 10);
        var owner = owners.findById(request.phone()).orElseThrow(this::unauthorized);
        if (!encoder.matches(request.password(), owner.getPasswordHash())) throw unauthorized();
        limiter.reset(key);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(owner.getPhone(), owner.getRevision()));
        return new TokenResponse(token);
    }

    private ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Số điện thoại hoặc mật khẩu không đúng.");
    }

    @Override
    @Transactional
    public void changePassword(String phone, ChangePasswordRequest request, String ip) {
        String key = "change:" + ip;
        limiter.check(key, 10);
        var owner = owners.findById(phone).orElseThrow(this::unauthorized);
        if (!encoder.matches(request.currentPassword(), owner.getPasswordHash())) {
            throw ApiException.invalid("Mật khẩu hiện tại không đúng.");
        }
        String password = request.newPassword();
        if (password.equals(request.currentPassword()) || password.equals("admin123")) {
            throw ApiException.invalid("Hãy chọn mật khẩu mới khác mật khẩu hiện tại và mật khẩu mặc định.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalid("Mật khẩu mới vượt quá 72 byte.");
        }
        owner.setPasswordHash(encoder.encode(password));
        devices.disable(phone, null, clock.instant());
        limiter.reset(key);
    }

    @Override
    public Authentication authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) return null;
        Session session = sessions.getIfPresent(header.substring(7));
        // Đổi mật khẩu tăng revision, kể cả phiên ở tiến trình khác cũng hết hiệu lực.
        if (session == null || !owners.existsByPhoneAndRevision(session.phone(), session.revision())) return null;
        return UsernamePasswordAuthenticationToken.authenticated(session.phone(), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Override
    public void logout(String header) {
        sessions.invalidate(header.substring(7));
    }
}
