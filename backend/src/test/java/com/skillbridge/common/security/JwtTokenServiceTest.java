package com.skillbridge.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenServiceTest {

    private static final String SECRET = "unit-test-secret-key-with-more-than-32-bytes!";

    @Test
    void shouldIssueAndValidateAccessToken() {
        var props = new AuthProperties(SECRET, 300, 3600, false);
        var service = new JwtTokenService(props, new ObjectMapper());
        UUID userId = UUID.randomUUID();

        String token = service.issueAccessToken(userId, "minh@skillbridge.vn", List.of("USER"));
        var parsed = service.parseAndValidate(token);

        assertTrue(parsed.isPresent());
        assertEquals(userId, parsed.get().userId());
        assertEquals("minh@skillbridge.vn", parsed.get().email());
        assertEquals(List.of("USER"), parsed.get().roles());
    }

    @Test
    void shouldRejectTamperedToken() {
        var props = new AuthProperties(SECRET, 300, 3600, false);
        var service = new JwtTokenService(props, new ObjectMapper());

        String token = service.issueAccessToken(UUID.randomUUID(), "minh@skillbridge.vn", List.of("USER"));
        String tampered = token.substring(0, token.length() - 2) + "aa";

        assertTrue(service.parseAndValidate(tampered).isEmpty());
    }

    @Test
    void shouldRejectExpiredToken() {
        var props = new AuthProperties(SECRET, -10, 3600, false);
        var service = new JwtTokenService(props, new ObjectMapper());

        String token = service.issueAccessToken(UUID.randomUUID(), "minh@skillbridge.vn", List.of("USER"));

        assertTrue(service.parseAndValidate(token).isEmpty());
    }
}
