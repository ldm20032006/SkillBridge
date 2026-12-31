package com.skillbridge.modules.auth.dto;

import java.util.List;
import java.util.UUID;

public record AuthUserView(
        UUID userId,
        String email,
        String username,
        String displayName,
        String status,
        boolean emailVerified,
        List<String> roles
) {
}
