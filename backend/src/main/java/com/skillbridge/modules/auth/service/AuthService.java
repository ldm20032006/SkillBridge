package com.skillbridge.modules.auth.service;

import com.skillbridge.common.exception.ApiException;
import com.skillbridge.common.security.AuthProperties;
import com.skillbridge.common.security.JwtTokenService;
import com.skillbridge.modules.auth.domain.RefreshToken;
import com.skillbridge.modules.auth.domain.UserAccount;
import com.skillbridge.modules.auth.dto.AuthTokenResponse;
import com.skillbridge.modules.auth.dto.AuthUserView;
import com.skillbridge.modules.auth.dto.LoginRequest;
import com.skillbridge.modules.auth.dto.LogoutRequest;
import com.skillbridge.modules.auth.dto.RefreshTokenRequest;
import com.skillbridge.modules.auth.dto.RegisterRequest;
import com.skillbridge.modules.auth.repository.RefreshTokenRepository;
import com.skillbridge.modules.auth.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private static final String DEFAULT_ROLE_CODE = "USER";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String STATUS_PENDING_VERIFICATION = "PENDING_VERIFICATION";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserAccountRepository userAccountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final AuthProperties authProperties;
    private final JdbcTemplate jdbcTemplate;

    public AuthService(
            UserAccountRepository userAccountRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            AuthProperties authProperties,
            JdbcTemplate jdbcTemplate
    ) {
        this.userAccountRepository = userAccountRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.authProperties = authProperties;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public AuthTokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String username = normalizeOptional(request.username());

        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "email: Email này đã được đăng ký.");
        }
        if (username != null && userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_ALREADY_EXISTS", "username: Tên đăng nhập đã tồn tại.");
        }

        UUID userId = UUID.randomUUID();
        String initialStatus = authProperties.requireEmailVerification()
                ? STATUS_PENDING_VERIFICATION
                : STATUS_ACTIVE;
        UserAccount account = new UserAccount(
                userId,
                email,
                username,
                passwordEncoder.encode(request.password()),
                initialStatus,
                !authProperties.requireEmailVerification()
        );
        userAccountRepository.saveAndFlush(account);

        String displayName = resolveDisplayName(request.displayName(), username, email);
        jdbcTemplate.update(
                "INSERT INTO user_profiles (user_id, display_name, visibility) VALUES (?, ?, 'PUBLIC')",
                userId,
                displayName
        );
        jdbcTemplate.update(
                """
                INSERT INTO user_roles (user_id, role_id)
                SELECT ?, role_id FROM roles WHERE code = ?
                ON CONFLICT (user_id, role_id) DO NOTHING
                """,
                userId,
                DEFAULT_ROLE_CODE
        );

        List<String> roles = List.of(DEFAULT_ROLE_CODE);
        return issueSession(account, displayName, roles, normalizeOptional(request.deviceToken()));
    }

    @Transactional
    public AuthTokenResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        UserAccount account = userAccountRepository
                .findByEmailIgnoreCaseOrUsernameIgnoreCase(identifier, identifier)
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (STATUS_DISABLED.equals(account.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Tài khoản của bạn đã bị vô hiệu hóa.");
        }

        List<String> roles = loadRoles(account.getUserId());
        String displayName = loadDisplayName(account.getUserId(), account.getUsername(), account.getEmail());
        return issueSession(account, displayName, roles, normalizeOptional(request.deviceToken()));
    }

    @Transactional
    public AuthTokenResponse refresh(RefreshTokenRequest request) {
        Instant now = Instant.now();
        String tokenHash = hashToken(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."));

        if (!existing.isActive(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.");
        }

        UserAccount account = userAccountRepository.findById(existing.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Phiên đăng nhập không hợp lệ."));
        if (STATUS_DISABLED.equals(account.getStatus())) {
            existing.revoke(now);
            refreshTokenRepository.save(existing);
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Tài khoản của bạn đã bị vô hiệu hóa.");
        }

        // Token rotation: revoke the consumed refresh token before issuing a new one.
        existing.revoke(now);
        refreshTokenRepository.save(existing);

        List<String> roles = loadRoles(account.getUserId());
        String displayName = loadDisplayName(account.getUserId(), account.getUsername(), account.getEmail());
        return issueSession(account, displayName, roles, existing.getDeviceToken());
    }

    @Transactional
    public void logout(UUID authenticatedUserId, LogoutRequest request) {
        Instant now = Instant.now();
        String rawRefreshToken = request != null ? normalizeOptional(request.refreshToken()) : null;
        String deviceToken = request != null ? normalizeOptional(request.deviceToken()) : null;

        UUID targetUserId = authenticatedUserId;
        if (rawRefreshToken != null) {
            String tokenHash = hashToken(rawRefreshToken);
            var existingOpt = refreshTokenRepository.findByTokenHash(tokenHash);
            if (existingOpt.isPresent()) {
                RefreshToken existing = existingOpt.get();
                if (existing.getRevokedAt() == null) {
                    existing.revoke(now);
                    refreshTokenRepository.save(existing);
                }
                if (targetUserId == null) {
                    targetUserId = existing.getUserId();
                }
                if (deviceToken == null) {
                    deviceToken = existing.getDeviceToken();
                }
            }
        } else if (authenticatedUserId != null) {
            refreshTokenRepository.revokeAllActiveByUserId(authenticatedUserId, now);
        }

        // BR-NOTI-022: Hủy liên kết Push của thiết bị khi đăng xuất.
        if (targetUserId != null && deviceToken != null) {
            jdbcTemplate.update(
                    "DELETE FROM push_devices WHERE user_id = ? AND token_ref = ?",
                    targetUserId,
                    deviceToken
            );
        }
    }

    @Transactional(readOnly = true)
    public AuthUserView getCurrentUser(UUID userId) {
        UserAccount account = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ."));
        List<String> roles = loadRoles(userId);
        String displayName = loadDisplayName(userId, account.getUsername(), account.getEmail());
        return toUserView(account, displayName, roles);
    }

    private AuthTokenResponse issueSession(UserAccount account, String displayName, List<String> roles, String deviceToken) {
        String accessToken = jwtTokenService.issueAccessToken(account.getUserId(), account.getEmail(), roles);
        String rawRefreshToken = generateOpaqueToken();
        Instant expiresAt = Instant.now().plusSeconds(authProperties.refreshTokenTtlSeconds());

        RefreshToken refreshToken = new RefreshToken(
                UUID.randomUUID(),
                account.getUserId(),
                hashToken(rawRefreshToken),
                deviceToken,
                expiresAt
        );
        refreshTokenRepository.save(refreshToken);

        return new AuthTokenResponse(
                "Bearer",
                accessToken,
                rawRefreshToken,
                jwtTokenService.getAccessTokenTtlSeconds(),
                toUserView(account, displayName, roles)
        );
    }

    private List<String> loadRoles(UUID userId) {
        List<String> roles = jdbcTemplate.queryForList(
                """
                SELECT r.code
                FROM user_roles ur
                JOIN roles r ON r.role_id = ur.role_id
                WHERE ur.user_id = ?
                ORDER BY r.code
                """,
                String.class,
                userId
        );
        return roles.isEmpty() ? List.of(DEFAULT_ROLE_CODE) : roles;
    }

    private String loadDisplayName(UUID userId, String username, String email) {
        List<String> names = jdbcTemplate.queryForList(
                "SELECT display_name FROM user_profiles WHERE user_id = ? LIMIT 1",
                String.class,
                userId
        );
        if (!names.isEmpty() && names.get(0) != null && !names.get(0).isBlank()) {
            return names.get(0);
        }
        return resolveDisplayName(null, username, email);
    }

    private AuthUserView toUserView(UserAccount account, String displayName, List<String> roles) {
        return new AuthUserView(
                account.getUserId(),
                account.getEmail(),
                account.getUsername(),
                displayName,
                account.getStatus(),
                account.isEmailVerified(),
                roles
        );
    }

    private ApiException invalidCredentials() {
        // FR-AUTH-002: Thông báo chung, không tiết lộ tài khoản có tồn tại hay không.
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email/tên đăng nhập hoặc mật khẩu không đúng.");
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String resolveDisplayName(String displayName, String username, String email) {
        String normalized = normalizeOptional(displayName);
        if (normalized != null) {
            return normalized;
        }
        if (username != null && !username.isBlank()) {
            return username;
        }
        int atIdx = email.indexOf('@');
        return atIdx > 0 ? email.substring(0, atIdx) : email;
    }

    private static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể băm refresh token.", ex);
        }
    }
}
