
package com.loanengine.application.controller;

import com.loanengine.application.dto.LoginResponse;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.entity.Role;
import com.loanengine.application.exception.EmailAlreadyRegisteredException;
import com.loanengine.application.service.LoginService;
import com.loanengine.application.service.UserRegistrationService;
import com.loanengine.application.config.TestCacheConfig;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestCacheConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRegistrationService userRegistrationService;

    @MockitoBean
    private LoginService loginService;

    // =====================================================
    // REGISTRATION TESTS
    // =====================================================

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        RegisterResponse response = new RegisterResponse(
                1L,
                "customer@example.com",
                Role.CUSTOMER,
                LocalDateTime.now()
        );

        when(userRegistrationService.registerUser(any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                    "firstName": "Test",
                                    "lastName": "Customer",
                                    "email": "customer@example.com",
                                    "phoneNumber": "9876543210",
                                    "dateOfBirth": "1998-08-20",
                                    "password": "Password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email")
                        .value("customer@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userRegistrationService)
                .registerUser(any());
    }

    @Test
    void shouldRejectInvalidRegistrationEmail() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                    "email": "invalid-email",
                                    "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(userRegistrationService, never())
                .registerUser(any());
    }

    @Test
    void shouldRejectWeakRegistrationPassword() throws Exception {

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                    "firstName": "Test",
                                    "lastName": "Customer",
                                    "email": "customer@example.com",
                                    "phoneNumber": "9876543210",
                                    "dateOfBirth": "1998-08-20",
                                    "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(userRegistrationService, never())
                .registerUser(any());
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyRegistered()
            throws Exception {

        when(userRegistrationService.registerUser(any()))
                .thenThrow(
                        new EmailAlreadyRegisteredException(
                                "An account with this email already exists"
                        )
                );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                    "firstName": "Test",
                                    "lastName": "Customer",
                                    "email": "customer@example.com",
                                    "phoneNumber": "9876543210",
                                    "dateOfBirth": "1998-08-20",
                                    "password": "Password123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Email Already Registered"));

        verify(userRegistrationService)
                .registerUser(any());
    }

    // =====================================================
    // LOGIN TESTS
    // =====================================================

    @Test
    void shouldLoginSuccessfullyAndReturnJwtResponse()
            throws Exception {

        LoginResponse response = new LoginResponse(
                "mock-jwt-token",
                "Bearer",
                3600L,
                "customer@example.com",
                "CUSTOMER"
        );

        when(loginService.login(any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                    "firstName": "Test",
                                    "lastName": "Customer",
                                    "email": "customer@example.com",
                                    "phoneNumber": "9876543210",
                                    "dateOfBirth": "1998-08-20",
                                    "password": "Password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("mock-jwt-token"))
                .andExpect(jsonPath("$.tokenType")
                        .value("Bearer"))
                .andExpect(jsonPath("$.expiresIn")
                        .value(3600))
                .andExpect(jsonPath("$.email")
                        .value("customer@example.com"))
                .andExpect(jsonPath("$.role")
                        .value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(loginService)
                .login(any());
    }

    @Test
    void shouldRejectLoginWithInvalidEmail()
            throws Exception {

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                    "email": "invalid-email",
                                    "password": "Password123"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(loginService, never())
                .login(any());
    }

    @Test
    void shouldRejectLoginWhenPasswordIsBlank()
            throws Exception {

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                    "email": "customer@example.com",
                                    "password": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(loginService, never())
                .login(any());
    }

    @Test
    void shouldReturn401WhenCredentialsAreInvalid()
            throws Exception {

        when(loginService.login(any()))
                .thenThrow(
                        new BadCredentialsException(
                                "Bad credentials"
                        )
                );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                    "email": "customer@example.com",
                                    "password": "WrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title")
                        .value("Unauthorized"))
                .andExpect(jsonPath("$.detail")
                        .value("Invalid email or password"));

        verify(loginService)
                .login(any());
    }
}
