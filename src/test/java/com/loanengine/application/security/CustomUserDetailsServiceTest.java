package com.loanengine.application.security;

import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    private User customerUser;

    @BeforeEach
    void setUp() {
        customerUser = new User(
                "customer@example.com",
                "hashedPassword123",
                Role.CUSTOMER
        );
    }

    @Test
    void shouldLoadUserSuccessfully() {

        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(customerUser));

        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername(
                        "customer@example.com"
                );

        assertNotNull(userDetails);
        assertEquals("customer@example.com", userDetails.getUsername());
        assertEquals("hashedPassword123", userDetails.getPassword());
        assertTrue(userDetails.isEnabled());
        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CUSTOMER")));

        verify(userRepository).findByEmail("customer@example.com");
    }

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername(
                        "unknown@example.com"
                )
        );

        verify(userRepository).findByEmail("unknown@example.com");
    }

    @Test
    void shouldLoadDisabledUserAsDisabled() {

        User disabledUser = new User(
                "disabled@example.com",
                "hashedPassword123",
                Role.CUSTOMER
        );

        disabledUser.setEnabled(false);

        when(userRepository.findByEmail("disabled@example.com"))
                .thenReturn(Optional.of(disabledUser));

        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername(
                        "disabled@example.com"
                );

        assertNotNull(userDetails);
        assertFalse(userDetails.isEnabled());
    }

    @Test
    void shouldAssignLoanOfficerRoleCorrectly() {

        User loanOfficer = new User(
                "officer@example.com",
                "hashedPassword123",
                Role.LOAN_OFFICER
        );

        when(userRepository.findByEmail("officer@example.com"))
                .thenReturn(Optional.of(loanOfficer));

        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername(
                        "officer@example.com"
                );

        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_LOAN_OFFICER")));
    }

    @Test
    void shouldAssignAdminRoleCorrectly() {

        User admin = new User(
                "admin@example.com",
                "hashedPassword123",
                Role.ADMIN
        );

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        UserDetails userDetails =
                customUserDetailsService.loadUserByUsername(
                        "admin@example.com"
                );

        assertTrue(userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_ADMIN")));
    }
}