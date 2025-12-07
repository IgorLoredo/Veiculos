package com.example.veiculos.security;

import com.example.veiculos.infrastructure.adapters.input.web.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "super-secret-test-key-that-is-long-enough-123456";

    @Test
    void shouldGenerateTokenWithSubjectRolesAndExpiration() {
        JwtService jwtService = new JwtService(SECRET, 5);
        var authorities = List.of(
                new SimpleGrantedAuthority("ROLE_ADMIN"),
                new SimpleGrantedAuthority("ROLE_USER")
        );

        String token = jwtService.generateToken("admin", authorities);
        Claims claims = jwtService.parse(token);

        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get("roles", String.class)).contains("ROLE_ADMIN", "ROLE_USER");
        assertThat(jwtService.isValid(token, "admin")).isTrue();
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(300);
    }

    @Test
    void shouldReturnFalseWhenUsernameDoesNotMatch() {
        JwtService jwtService = new JwtService(SECRET, 10);
        String token = jwtService.generateToken(
                "user",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        assertThat(jwtService.isValid(token, "another-user")).isFalse();
    }

    @Test
    void shouldThrowWhenTokenExpired() {
        JwtService jwtService = new JwtService(SECRET, -1);
        String token = jwtService.generateToken(
                "user",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        assertThatThrownBy(() -> jwtService.isValid(token, "user"))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }
}
