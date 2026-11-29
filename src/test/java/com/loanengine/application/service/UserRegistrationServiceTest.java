package com.loanengine.application.service;

import com.loanengine.application.dto.RegisterRequest;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.EmailAlreadyRegisteredException;
import com.loanengine.application.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserRegistrationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserRegistrationService userRegistrationService;

    @Test
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "customer@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response =
                userRegistrationService.registerUser(request);

        assertNotNull(response);
        assertEquals("customer@example.com", response.email());
        assertEquals(Role.CUSTOMER, response.role());

        verify(userRepository).existsByEmail("customer@example.com");
        verify(passwordEncoder).encode("Password123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldNormalizeEmailToLowercase() {

        RegisterRequest request = new RegisterRequest(
                "  CUSTOMER@EXAMPLE.COM  ",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response =
                userRegistrationService.registerUser(request);

        assertEquals("customer@example.com", response.email());

        verify(userRepository).existsByEmail("customer@example.com");
    }

    @Test
    void shouldHashPasswordBeforeSavingUser() {

        RegisterRequest request = new RegisterRequest(
                "customer@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("$2a$hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        userRegistrationService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("$2a$hashedPassword", savedUser.getPassword());
        assertNotEquals("Password123", savedUser.getPassword());

        verify(passwordEncoder).encode("Password123");
    }

    @Test
    void shouldAssignCustomerRoleDuringRegistration() {

        RegisterRequest request = new RegisterRequest(
                "customer@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        userRegistrationService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        assertEquals(Role.CUSTOMER, userCaptor.getValue().getRole());
    }

    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest(
                "customer@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> userRegistrationService.registerUser(request)
        );

        verify(userRepository).existsByEmail("customer@example.com");

        verify(userRepository, never()).save(any(User.class));

        verify(passwordEncoder, never()).encode(anyString());
    }


    @Test
    void shouldRegisterLoanOfficerWithValidInvitationCode() {
        ReflectionTestUtils.setField(userRegistrationService, "configuredLoanOfficerCode", "OFFICER-INVITE-2026");

        RegisterRequest request = new RegisterRequest(
                "officer@example.com",
                "Password123",
                Role.LOAN_OFFICER,
                "OFFICER-INVITE-2026"
        );

        when(userRepository.existsByEmail("officer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response = userRegistrationService.registerUser(request);

        assertNotNull(response);
        assertEquals("officer@example.com", response.email());
        assertEquals(Role.LOAN_OFFICER, response.role());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(Role.LOAN_OFFICER, userCaptor.getValue().getRole());
    }

    @Test
    void shouldRejectLoanOfficerRegistrationWithInvalidInvitationCode() {
        ReflectionTestUtils.setField(userRegistrationService, "configuredLoanOfficerCode", "CORRECT-CODE");

        RegisterRequest request = new RegisterRequest(
                "officer@example.com",
                "Password123",
                Role.LOAN_OFFICER,
                "WRONG-CODE"
        );

        when(userRepository.existsByEmail("officer@example.com")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> userRegistrationService.registerUser(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void shouldRejectLoanOfficerRegistrationWhenInvitationCodeIsMissing() {
        ReflectionTestUtils.setField(userRegistrationService, "configuredLoanOfficerCode", "CORRECT-CODE");

        RegisterRequest request = new RegisterRequest(
                "officer@example.com",
                "Password123",
                Role.LOAN_OFFICER,
                null
        );

        when(userRepository.existsByEmail("officer@example.com")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> userRegistrationService.registerUser(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void shouldRejectPublicAdminRegistration() {
        RegisterRequest request = new RegisterRequest(
                "admin@example.com",
                "Password123",
                Role.ADMIN,
                null
        );

        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> userRegistrationService.registerUser(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void shouldNotExposePasswordInRegistrationResponse() {

        RegisterRequest request = new RegisterRequest(
                "customer@example.com",
                "Password123"
        );

        when(userRepository.existsByEmail("customer@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("hashedPassword");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RegisterResponse response =
                userRegistrationService.registerUser(request);

        assertNotNull(response);

        // Response DTO contains no password field.
        assertEquals("customer@example.com", response.email());
        assertEquals(Role.CUSTOMER, response.role());
    }
}