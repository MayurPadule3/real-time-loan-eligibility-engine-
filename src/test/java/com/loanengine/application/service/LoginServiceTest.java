
package com.loanengine.application.service;

import com.loanengine.application.dto.LoginRequest;
import com.loanengine.application.dto.LoginResponse;
import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.repository.UserRepository;
import com.loanengine.application.security.JwtTokenService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private AuthenticationManager authenticationManager;
    private UserRepository userRepository;
    private JwtTokenService jwtTokenService;

    private LoginService loginService;

    @BeforeEach
    void setUp() {

        authenticationManager =
                mock(AuthenticationManager.class);

        userRepository =
                mock(UserRepository.class);

        jwtTokenService =
                mock(JwtTokenService.class);

        loginService = new LoginService(
                authenticationManager,
                userRepository,
                jwtTokenService
        );
    }

    @Test
    void shouldLoginSuccessfullyAndReturnToken() {

        String email = "customer@example.com";
        String password = "Password123";
        String token = "mock-jwt-token";

        LoginRequest request =
                new LoginRequest(email, password);

        User user = new User(
                email,
                "hashed-password",
                Role.CUSTOMER
        );

        when(authenticationManager.authenticate(any()))
                .thenReturn(mock(Authentication.class));

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(jwtTokenService.generateToken(user))
                .thenReturn(token);

        when(jwtTokenService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response =
                loginService.login(request);

        assertNotNull(response);

        assertEquals(token, response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600L, response.expiresIn());
        assertEquals(email, response.email());
        assertEquals("CUSTOMER", response.role());

        verify(authenticationManager)
                .authenticate(any(
                        UsernamePasswordAuthenticationToken.class
                ));

        verify(userRepository)
                .findByEmail(email);

        verify(jwtTokenService)
                .generateToken(user);

        verify(jwtTokenService)
                .getExpirationSeconds();
    }

    @Test
    void shouldNormalizeEmailBeforeAuthentication() {

        LoginRequest request =
                new LoginRequest(
                        "  CUSTOMER@EXAMPLE.COM  ",
                        "Password123"
                );

        User user = new User(
                "customer@example.com",
                "hashed-password",
                Role.CUSTOMER
        );

        when(authenticationManager.authenticate(any()))
                .thenReturn(mock(Authentication.class));

        when(userRepository.findByEmail(
                "customer@example.com"
        )).thenReturn(Optional.of(user));

        when(jwtTokenService.generateToken(user))
                .thenReturn("mock-token");

        when(jwtTokenService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response =
                loginService.login(request);

        assertEquals(
                "customer@example.com",
                response.email()
        );

        ArgumentCaptor<UsernamePasswordAuthenticationToken>
                authenticationCaptor =
                ArgumentCaptor.forClass(
                        UsernamePasswordAuthenticationToken.class
                );

        verify(authenticationManager)
                .authenticate(authenticationCaptor.capture());

        UsernamePasswordAuthenticationToken authentication =
                authenticationCaptor.getValue();

        assertEquals(
                "customer@example.com",
                authentication.getPrincipal()
        );

        assertEquals(
                "Password123",
                authentication.getCredentials()
        );

        verify(userRepository)
                .findByEmail("customer@example.com");
    }

    @Test
    void shouldNotGenerateTokenWhenAuthenticationFails() {

        LoginRequest request =
                new LoginRequest(
                        "customer@example.com",
                        "WrongPassword"
                );

        RuntimeException authenticationException =
                new RuntimeException("Authentication failed");

        when(authenticationManager.authenticate(any()))
                .thenThrow(authenticationException);

        RuntimeException thrown =
                assertThrows(
                        RuntimeException.class,
                        () -> loginService.login(request)
                );

        assertSame(
                authenticationException,
                thrown
        );

        verify(authenticationManager)
                .authenticate(any());

        verifyNoInteractions(userRepository);

        verify(jwtTokenService, never())
                .generateToken(any());

        verify(jwtTokenService, never())
                .getExpirationSeconds();
    }

    @Test
    void shouldReturnCorrectRoleForLoanOfficer() {

        String email = "officer@example.com";

        LoginRequest request =
                new LoginRequest(
                        email,
                        "Password123"
                );

        User user = new User(
                email,
                "hashed-password",
                Role.LOAN_OFFICER
        );

        when(authenticationManager.authenticate(any()))
                .thenReturn(mock(Authentication.class));

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(jwtTokenService.generateToken(user))
                .thenReturn("loan-officer-token");

        when(jwtTokenService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response =
                loginService.login(request);

        assertEquals(
                "LOAN_OFFICER",
                response.role()
        );

        assertEquals(
                "loan-officer-token",
                response.accessToken()
        );
    }

    @Test
    void shouldReturnCorrectRoleForAdmin() {

        String email = "admin@example.com";

        LoginRequest request =
                new LoginRequest(
                        email,
                        "Password123"
                );

        User user = new User(
                email,
                "hashed-password",
                Role.ADMIN
        );

        when(authenticationManager.authenticate(any()))
                .thenReturn(mock(Authentication.class));

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(jwtTokenService.generateToken(user))
                .thenReturn("admin-token");

        when(jwtTokenService.getExpirationSeconds())
                .thenReturn(3600L);

        LoginResponse response =
                loginService.login(request);

        assertEquals(
                "ADMIN",
                response.role()
        );

        assertEquals(
                "admin-token",
                response.accessToken()
        );
    }

    @Test
    void shouldNotLookupUserWhenAuthenticationFails() {

        LoginRequest request =
                new LoginRequest(
                        "unknown@example.com",
                        "WrongPassword"
                );

        when(authenticationManager.authenticate(any()))
                .thenThrow(
                        new RuntimeException("Bad credentials")
                );

        assertThrows(
                RuntimeException.class,
                () -> loginService.login(request)
        );

        verify(userRepository, never())
                .findByEmail(anyString());
    }
}
