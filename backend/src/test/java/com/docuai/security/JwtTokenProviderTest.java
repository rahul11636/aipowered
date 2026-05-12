package com.docuai.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret",
                "docuai-super-secret-key-for-testing-minimum-256-bits-long-security");
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", 86400000L);
        ReflectionTestUtils.setField(jwtTokenProvider, "refreshExpiration", 604800000L);

        userDetails = org.springframework.security.core.userdetails.User.builder()
                .username("test@docuai.com")
                .password("password")
                .authorities(List.of())
                .build();
    }

    @Test
    void generateToken_ShouldReturnNonNullToken() {
        String token = jwtTokenProvider.generateToken(userDetails);
        assertThat(token).isNotNull().isNotBlank();
    }

    @Test
    void extractUsername_ShouldReturnCorrectEmail() {
        String token = jwtTokenProvider.generateToken(userDetails);
        String username = jwtTokenProvider.extractUsername(token);
        assertThat(username).isEqualTo("test@docuai.com");
    }

    @Test
    void isTokenValid_ShouldReturnTrue_ForValidToken() {
        String token = jwtTokenProvider.generateToken(userDetails);
        assertThat(jwtTokenProvider.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForDifferentUser() {
        String token = jwtTokenProvider.generateToken(userDetails);

        UserDetails otherUser = org.springframework.security.core.userdetails.User.builder()
                .username("other@docuai.com")
                .password("pass")
                .authorities(List.of())
                .build();

        assertThat(jwtTokenProvider.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForExpiredToken() {
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", -1000L);
        String token = jwtTokenProvider.generateToken(userDetails);
        assertThat(jwtTokenProvider.isTokenValid(token, userDetails)).isFalse();
        // Reset
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpiration", 86400000L);
    }

    @Test
    void generateRefreshToken_ShouldHaveLongerExpiry() {
        String accessToken = jwtTokenProvider.generateToken(userDetails);
        String refreshToken = jwtTokenProvider.generateRefreshToken(userDetails);
        assertThat(refreshToken).isNotNull();
        assertThat(
                jwtTokenProvider.extractExpiration(refreshToken).after(
                        jwtTokenProvider.extractExpiration(accessToken)
                )
        ).isTrue();
    }

    @Test
    void extractUsername_ShouldThrow_ForInvalidToken() {
        assertThatThrownBy(() -> jwtTokenProvider.extractUsername("invalid.jwt.token"))
                .isInstanceOf(Exception.class);
    }
}
