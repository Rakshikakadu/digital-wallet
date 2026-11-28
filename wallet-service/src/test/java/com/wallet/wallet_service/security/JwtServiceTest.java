package com.wallet.wallet_service.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-characters-long";

    private final JwtService jwtService =
            new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(15)));

    @Test
    void validToken_returnsUserDetails() {
        String token = jwtService.generateToken(1L, "rahul@test.com");

        Optional<AuthenticatedUser> result = jwtService.parseToken(token);

        assertThat(result).isPresent();
        assertThat(result.get().userId()).isEqualTo(1L);
        assertThat(result.get().email()).isEqualTo("rahul@test.com");
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtService.generateToken(1L, "rahul@test.com");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(jwtService.parseToken(tampered)).isEmpty();
    }

    @Test
    void tokenSignedWithDifferentSecret_isRejected() {
        JwtService otherService = new JwtService(new JwtProperties(
                "a-completely-different-secret-key-of-32-plus-chars", Duration.ofMinutes(15)));
        String foreignToken = otherService.generateToken(1L, "rahul@test.com");

        assertThat(jwtService.parseToken(foreignToken)).isEmpty();
    }

    @Test
    void expiredToken_isRejected() {
        JwtService expiredService = new JwtService(new JwtProperties(SECRET, Duration.ofSeconds(-1)));
        String expiredToken = expiredService.generateToken(1L, "rahul@test.com");

        assertThat(jwtService.parseToken(expiredToken)).isEmpty();
    }

    @Test
    void garbageInput_isRejected() {
        assertThat(jwtService.parseToken("not-a-jwt")).isEmpty();
        assertThat(jwtService.parseToken("")).isEmpty();
    }
}