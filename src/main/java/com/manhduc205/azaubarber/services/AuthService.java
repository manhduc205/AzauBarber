package com.manhduc205.azaubarber.services;

import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.TokenResponse;
import org.springframework.security.core.Authentication;

public interface AuthService {
    TokenResponse login(LoginRequest request, String ip);
    String challenge(String ip);
    TokenResponse restore(RestoreRequest request);
    void changePassword(String phone, ChangePasswordRequest request, String ip);
    Authentication authenticate(String header);
    void logout(String header);
}
