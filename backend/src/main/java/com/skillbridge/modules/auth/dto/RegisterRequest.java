package com.skillbridge.modules.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email không được để trống.")
        @Email(message = "Email không đúng định dạng.")
        @Size(max = 255, message = "Email tối đa 255 ký tự.")
        String email,

        @Pattern(regexp = "^$|^[a-zA-Z0-9._-]{3,64}$", message = "Tên đăng nhập gồm 3-64 ký tự (chữ, số, ., _, -).")
        String username,

        @NotBlank(message = "Mật khẩu không được để trống.")
        @Size(min = 8, max = 128, message = "Mật khẩu phải từ 8 đến 128 ký tự.")
        String password,

        @Size(max = 120, message = "Tên hiển thị tối đa 120 ký tự.")
        String displayName,

        @Size(max = 512, message = "Device token tối đa 512 ký tự.")
        String deviceToken
) {
}
