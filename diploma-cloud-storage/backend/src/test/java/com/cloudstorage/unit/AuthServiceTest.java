package com.cloudstorage.unit;

import com.cloudstorage.model.dto.LoginRequest;
import com.cloudstorage.model.dto.LoginResponse;
import com.cloudstorage.service.AuthService;
import com.cloudstorage.service.JwtService;
import com.cloudstorage.service.TokenBlacklistService;
import com.cloudstorage.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserService userService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @InjectMocks
    private AuthService authService;

    private LoginRequest validRequest;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        validRequest = new LoginRequest("test@example.com", "test123");
        userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("test@example.com");
    }

    @Test
    void shouldAuthenticateSuccessfully() {
        // given
        when(userService.loadUserByUsername(any())).thenReturn(userDetails);
        when(jwtService.generateToken(any())).thenReturn("jwt-token-123");

        // when
        LoginResponse response = authService.authenticate(validRequest);

        // then
        assertNotNull(response);
        assertNotNull(response.getAuthToken());
        assertEquals("jwt-token-123", response.getAuthToken());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userService).loadUserByUsername("test@example.com");
        verify(jwtService).generateToken(userDetails);
    }

    @Test
    void shouldThrowExceptionWhenAuthenticationFails() {
        // given
        doThrow(new RuntimeException("Authentication failed"))
                .when(authenticationManager).authenticate(any());

        // when & then
        assertThrows(RuntimeException.class, () -> authService.authenticate(validRequest));

        verify(authenticationManager).authenticate(any());
        verify(userService, never()).loadUserByUsername(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void shouldLogoutWithValidToken() {
        // given
        String token = "valid-token";

        // when
        authService.logout(token);

        // then
        verify(tokenBlacklistService).blacklistToken(token);
    }

    @Test
    void shouldNotBlacklistTokenWhenNull() {
        // given
        String token = null;

        // when
        authService.logout(token);

        // then
        verify(tokenBlacklistService, never()).blacklistToken(any());
    }

    @Test
    void shouldNotBlacklistTokenWhenEmpty() {
        // given
        String token = "";

        // when
        authService.logout(token);

        // then
        verify(tokenBlacklistService, never()).blacklistToken(any());
    }
}