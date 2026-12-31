package com.skillbridge.common.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Minimal HS256 JWT issuer/verifier using JDK crypto to avoid extra external dependencies.
 */
@Component
public class JwtTokenService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();

    private final byte[] secretBytes;
    private final long accessTokenTtlSeconds;
    private final ObjectMapper objectMapper;

    public JwtTokenService(AuthProperties authProperties, ObjectMapper objectMapper) {
        String secret = authProperties.jwtSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("skillbridge.auth.jwt-secret phải dài tối thiểu 32 bytes.");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.accessTokenTtlSeconds = authProperties.accessTokenTtlSeconds();
        this.objectMapper = objectMapper;
    }

    public String issueAccessToken(UUID userId, String email, List<String> roles) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", userId.toString());
            payload.put("email", email);
            payload.put("roles", roles);
            payload.put("iat", now);
            payload.put("exp", now + accessTokenTtlSeconds);

            String headerPart = BASE64_URL.encodeToString(objectMapper.writeValueAsBytes(header));
            String payloadPart = BASE64_URL.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerPart + "." + payloadPart;
            String signaturePart = BASE64_URL.encodeToString(hmacSha256(signingInput));

            return signingInput + "." + signaturePart;
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể tạo access token.", ex);
        }
    }

    public Optional<AuthenticatedUser> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = hmacSha256(signingInput);
            byte[] actualSig = BASE64_URL_DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                return Optional.empty();
            }

            byte[] payloadBytes = BASE64_URL_DECODER.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});

            Object expObj = claims.get("exp");
            if (!(expObj instanceof Number expNum)) {
                return Optional.empty();
            }
            if (Instant.now().getEpochSecond() >= expNum.longValue()) {
                return Optional.empty();
            }

            UUID userId = UUID.fromString(String.valueOf(claims.get("sub")));
            String email = String.valueOf(claims.get("email"));
            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles") instanceof List<?> list
                    ? list.stream().map(String::valueOf).toList()
                    : List.of();

            return Optional.of(new AuthenticatedUser(userId, email, roles));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlSeconds;
    }

    private byte[] hmacSha256(String input) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }
}
