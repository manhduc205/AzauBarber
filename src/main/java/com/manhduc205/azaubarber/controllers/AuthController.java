package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.configs.ClientAddress;
import com.manhduc205.azaubarber.services.AuthService;
import com.manhduc205.azaubarber.services.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;
    private final NotificationService notifications;
    private final ClientAddress address;

    @PostMapping("/admin/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        return auth.login(body, address.hash(request));
    }

    @PostMapping("/admin/session/challenge")
    public Map<String, String> challenge(HttpServletRequest request) {
        return Map.of("challenge", auth.challenge(address.hash(request)));
    }

    @PostMapping("/admin/session/restore")
    public TokenResponse restore(@Valid @RequestBody RestoreRequest body) {
        return auth.restore(body);
    }

    @PutMapping("/admin/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest body, HttpServletRequest request) {
        auth.changePassword(request.getUserPrincipal().getName(), body, address.hash(request));
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String header, Principal user,
                       @RequestParam(required = false) UUID deviceId) {
        if (deviceId != null) notifications.unregister(user.getName(), deviceId);
        auth.logout(header);
    }
}
