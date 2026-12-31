package com.skillbridge.modules.auth.web;

import com.skillbridge.common.security.AuthenticatedUser;
import com.skillbridge.common.web.ApiResponse;
import com.skillbridge.modules.auth.dto.AuthTokenResponse;
import com.skillbridge.modules.auth.dto.AuthUserView;
import com.skillbridge.modules.auth.dto.LoginRequest;
import com.skillbridge.modules.auth.dto.LogoutRequest;
import com.skillbridge.modules.auth.dto.RefreshTokenRequest;
import com.skillbridge.modules.auth.dto.RegisterRequest;
import com.skillbridge.modules.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(authService.register(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.login(request)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.refresh(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Map<String, String>>> logout(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody(required = false) LogoutRequest request
    ) {
        authService.logout(currentUser != null ? currentUser.userId() : null, request);
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "Đã đăng xuất thành công.")));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthUserView>> me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(currentUser.userId())));
    }
}
