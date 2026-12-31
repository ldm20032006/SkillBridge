package com.skillbridge.modules.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillbridge.common.exception.ApiException;
import com.skillbridge.common.security.AuthProperties;
import com.skillbridge.common.security.JwtTokenService;
import com.skillbridge.modules.auth.domain.RefreshToken;
import com.skillbridge.modules.auth.domain.UserAccount;
import com.skillbridge.modules.auth.dto.LoginRequest;
import com.skillbridge.modules.auth.dto.LogoutRequest;
import com.skillbridge.modules.auth.dto.RefreshTokenRequest;
import com.skillbridge.modules.auth.dto.RegisterRequest;
import com.skillbridge.modules.auth.repository.RefreshTokenRepository;
import com.skillbridge.modules.auth.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        var props = new AuthProperties("unit-test-secret-key-with-more-than-32-bytes!", 900, 604800, false);
        var jwtTokenService = new JwtTokenService(props, new ObjectMapper());
        authService = new AuthService(
                userAccountRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtTokenService,
                props,
                jdbcTemplate
        );
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        when(userAccountRepository.existsByEmailIgnoreCase("lananh@skillbridge.vn")).thenReturn(true);

        var ex = assertThrows(ApiException.class, () -> authService.register(
                new RegisterRequest("lananh@skillbridge.vn", "lananh", "StrongPass123", "Lan Anh", null)
        ));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("EMAIL_ALREADY_EXISTS", ex.getErrorCode());
    }

    @Test
    void registerShouldCreateUserProfileRoleAndSession() {
        when(userAccountRepository.existsByEmailIgnoreCase("new@skillbridge.vn")).thenReturn(false);
        when(userAccountRepository.existsByUsernameIgnoreCase("newuser")).thenReturn(false);

        var response = authService.register(
                new RegisterRequest("new@skillbridge.vn", "newuser", "StrongPass123", "New User", "dev-1")
        );

        assertNotNull(response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("new@skillbridge.vn", response.user().email());
        assertEquals("New User", response.user().displayName());
        assertEquals(List.of("USER"), response.user().roles());
        verify(userAccountRepository).saveAndFlush(any(UserAccount.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void loginShouldReturnGenericErrorForWrongPassword() {
        var account = new UserAccount(
                UUID.randomUUID(),
                "lananh@skillbridge.vn",
                "lananh",
                passwordEncoder.encode("CorrectPass123"),
                "ACTIVE",
                true
        );
        when(userAccountRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase("lananh@skillbridge.vn", "lananh@skillbridge.vn"))
                .thenReturn(Optional.of(account));

        var ex = assertThrows(ApiException.class, () -> authService.login(
                new LoginRequest("lananh@skillbridge.vn", "WrongPass", null)
        ));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals("INVALID_CREDENTIALS", ex.getErrorCode());
    }

    @Test
    void loginShouldRejectDisabledAccount() {
        var account = new UserAccount(
                UUID.randomUUID(),
                "disabled@skillbridge.vn",
                null,
                passwordEncoder.encode("CorrectPass123"),
                "DISABLED",
                true
        );
        when(userAccountRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase("disabled@skillbridge.vn", "disabled@skillbridge.vn"))
                .thenReturn(Optional.of(account));

        var ex = assertThrows(ApiException.class, () -> authService.login(
                new LoginRequest("disabled@skillbridge.vn", "CorrectPass123", null)
        ));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals("ACCOUNT_DISABLED", ex.getErrorCode());
    }

    @Test
    void refreshShouldRotateToken() {
        UUID userId = UUID.randomUUID();
        String oldRawToken = "old-refresh-token";
        var existingToken = new RefreshToken(
                UUID.randomUUID(),
                userId,
                AuthService.hashToken(oldRawToken),
                "device-xyz",
                Instant.now().plusSeconds(3600)
        );
        var account = new UserAccount(userId, "u@skillbridge.vn", "u1", "hash", "ACTIVE", true);

        when(refreshTokenRepository.findByTokenHash(existingToken.getTokenHash()))
                .thenReturn(Optional.of(existingToken));
        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(jdbcTemplate.queryForList(anyString(), eq(String.class), eq(userId)))
                .thenReturn(List.of("USER"))
                .thenReturn(List.of("User One"));

        var response = authService.refresh(new RefreshTokenRequest(oldRawToken));

        assertNotNull(existingToken.getRevokedAt());
        assertNotEquals(oldRawToken, response.refreshToken());
        assertEquals("u@skillbridge.vn", response.user().email());
    }

    @Test
    void logoutShouldRevokeRefreshTokenAndUnlinkPushDevice() {
        UUID userId = UUID.randomUUID();
        String rawToken = "active-refresh-token";
        var existingToken = new RefreshToken(
                UUID.randomUUID(),
                userId,
                AuthService.hashToken(rawToken),
                "push-device-001",
                Instant.now().plusSeconds(3600)
        );

        when(refreshTokenRepository.findByTokenHash(existingToken.getTokenHash()))
                .thenReturn(Optional.of(existingToken));

        authService.logout(userId, new LogoutRequest(rawToken, null));

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertNotNull(captor.getValue().getRevokedAt());
        verify(jdbcTemplate).update(
                "DELETE FROM push_devices WHERE user_id = ? AND token_ref = ?",
                userId,
                "push-device-001"
        );
    }
}
