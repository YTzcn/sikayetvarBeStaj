package com.sikayetvar.beStaj.auth.security;

import com.sikayetvar.beStaj.auth.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-for-unit-tests-min-32-bytes-long";

    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, 3600000));
        userDetails = User.withUsername("admin").password("hashed").authorities("ROLE_ADMIN").build();
    }

    @Test
    void generateToken_thenExtractUsername_returnsOriginalUsername() {
        String token = jwtService.generateToken(userDetails);

        assertThat(jwtService.extractUsername(token)).isEqualTo("admin");
    }

    @Test
    void isTokenValid_returnsTrueForMatchingUserAndUnexpiredToken() {
        String token = jwtService.generateToken(userDetails);

        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUser() {
        String token = jwtService.generateToken(userDetails);
        UserDetails otherUser = User.withUsername("other").password("x").authorities("ROLE_USER").build();

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    void isTokenValid_returnsFalseForExpiredToken() {
        JwtService expiredService = new JwtService(new JwtProperties(SECRET, -1000));
        String token = expiredService.generateToken(userDetails);

        assertThat(expiredService.isTokenValid(token, userDetails)).isFalse();
    }
}
