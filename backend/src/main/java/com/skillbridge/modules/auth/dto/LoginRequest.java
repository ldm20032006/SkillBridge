package com.skillbridge.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Vui lòng nhập email hoặc tên đăng nhập.")
        @Size(max = 255)
        String identifier,

        @NotBlank(message = "Vui lòng nhập mật khẩu.")
        @Size(max = 128)
        String password,

        @Size(max = 512)
        String deviceToken
) {
}
