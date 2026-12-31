package com.skillbridge.modules.auth.dto;

public record AuthTokenResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long expiresIn,
        AuthUserView user
) {
}
