package com.skillbridge.modules.auth.dto;

public record LogoutRequest(
        String refreshToken,
        String deviceToken
) {
}
