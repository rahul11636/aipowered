package com.docuai.service;

import com.docuai.dto.request.AuthRequest;
import com.docuai.dto.response.AuthResponse;
import com.docuai.entity.User;
import com.docuai.exception.AppException;
import com.docuai.repository.UserRepository;
import com.docuai.security.JwtTokenProvider;
import com.docuai.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserDetailsService userDetailsService;

    @InjectMocks private AuthServiceImpl authService;

    private User testUser;
    private UserDetails mockUserDetails;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user123")
                .email("test@example.com")
                .password("encoded_password")
                .fullName("Test User")
                .roles(Set.of(User.Role.USER))
                .enabled(true)
                .build();

        mockUserDetails = org.springframework.security.core.userdetails.User.builder()
                .username("test@example.com")
                .password("encoded_password")
                .roles("USER")
                .build();
    }

    @Test
    void register_ShouldReturnTokens_WhenValidRequest() {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail("newuser@example.com");
        request.setPassword("password123");
        request.setFullName("New User");

        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed_pass");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(userDetailsService.loadUserByUsername(any())).thenReturn(mockUserDetails);
        when(jwtTokenProvider.generateToken(any())).thenReturn("access_token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh_token");

        AuthResponse.TokenResponse response = authService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("access_token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh_token");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_ShouldThrowConflict_WhenEmailExists() {
        AuthRequest.Register request = new AuthRequest.Register();
        request.setEmail("existing@example.com");
        request.setPassword("password123");
        request.setFullName("User");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Email already registered");
    }

    @Test
    void login_ShouldReturnTokens_WhenValidCredentials() {
        AuthRequest.Login request = new AuthRequest.Login();
        request.setEmail("test@example.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(userDetailsService.loadUserByUsername(any())).thenReturn(mockUserDetails);
        when(jwtTokenProvider.generateToken(any())).thenReturn("access_token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh_token");

        AuthResponse.TokenResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isNotNull();
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void login_ShouldThrowUnauthorized_WhenBadCredentials() {
        AuthRequest.Login request = new AuthRequest.Login();
        request.setEmail("test@example.com");
        request.setPassword("wrong_password");

        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Invalid email or password");
    }
}
