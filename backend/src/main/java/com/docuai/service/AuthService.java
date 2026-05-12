package com.docuai.service;

import com.docuai.dto.request.AuthRequest;
import com.docuai.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse.TokenResponse register(AuthRequest.Register request);
    AuthResponse.TokenResponse login(AuthRequest.Login request);
    AuthResponse.TokenResponse refreshToken(String refreshToken);
}
