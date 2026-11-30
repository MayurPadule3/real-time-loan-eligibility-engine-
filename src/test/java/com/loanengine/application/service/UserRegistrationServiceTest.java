package com.loanengine.application.service;

import com.loanengine.application.dto.RegisterRequest;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.EmailAlreadyRegisteredException;
import com.loanengine.application.exception.InvalidRegistrationException;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserRegistrationServiceTest {
    @Mock UserRepository userRepository;
    @Mock CustomerRepository customerRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserRegistrationService service;

    private RegisterRequest customerRequest(String email) {
        return new RegisterRequest("Mayur", "Padule", email, "9876543210", LocalDate.of(1998, 8, 20), "Password123", Role.CUSTOMER, null);
    }

    @Test void registersCustomerAndCreatesCustomerProfile() {
        RegisterRequest request = customerRequest("CUSTOMER@example.com");
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArgument(0));
        RegisterResponse response = service.registerUser(request);
        assertEquals("customer@example.com", response.email());
        assertEquals(Role.CUSTOMER, response.role());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("hashed", userCaptor.getValue().getPassword());
        assertEquals("Mayur", userCaptor.getValue().getFirstName());
        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertEquals("Mayur", customerCaptor.getValue().getFirstName());
        assertEquals("customer@example.com", customerCaptor.getValue().getEmail());
    }

    @Test void normalizesEmailAndPhoneTrim() {
        RegisterRequest request = new RegisterRequest(" Mayur ", " Padule ", " CUSTOMER@EXAMPLE.COM ", " 9876543210 ", LocalDate.of(1998,8,20), "Password123", Role.CUSTOMER, null);
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(customerRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        service.registerUser(request);
        ArgumentCaptor<Customer> c = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(c.capture());
        assertEquals("customer@example.com", c.getValue().getEmail());
        assertEquals("9876543210", c.getValue().getPhoneNumber());
    }

    @Test void rejectsDuplicateEmailAcrossRepositories() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(true);
        assertThrows(EmailAlreadyRegisteredException.class, () -> service.registerUser(customerRequest("customer@example.com")));
        verify(userRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test void rejectsMissingPersonalInformation() {
        RegisterRequest request = new RegisterRequest("customer@example.com", "Password123");
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("customer@example.com")).thenReturn(false);
        assertThrows(InvalidRegistrationException.class, () -> service.registerUser(request));
        verify(userRepository, never()).save(any());
    }

    @Test void registersOfficerWithValidCodeWithoutCustomerRecord() {
        ReflectionTestUtils.setField(service, "configuredLoanOfficerCode", "OFFICER-CODE");
        RegisterRequest request = new RegisterRequest("Vikas", "Patil", "officer@example.com", "9876543211", LocalDate.of(1996,7,18), "Password123", Role.LOAN_OFFICER, "OFFICER-CODE");
        when(userRepository.existsByEmail("officer@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("officer@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        RegisterResponse response = service.registerUser(request);
        assertEquals(Role.LOAN_OFFICER, response.role());
        verify(customerRepository, never()).save(any());
    }

    @Test void rejectsInvalidOrMissingOfficerCode() {
        ReflectionTestUtils.setField(service, "configuredLoanOfficerCode", "VALID");
        RegisterRequest request = new RegisterRequest("Officer", "User", "officer@example.com", "9876543211", LocalDate.of(1996,7,18), "Password123", Role.LOAN_OFFICER, "WRONG");
        when(userRepository.existsByEmail("officer@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("officer@example.com")).thenReturn(false);
        assertThrows(InvalidRegistrationException.class, () -> service.registerUser(request));
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test void rejectsPublicAdminRegistration() {
        RegisterRequest request = new RegisterRequest("Admin", "User", "admin@example.com", "9876543212", LocalDate.of(1990,1,1), "Password123", Role.ADMIN, null);
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(customerRepository.existsByEmail("admin@example.com")).thenReturn(false);
        assertThrows(InvalidRegistrationException.class, () -> service.registerUser(request));
        verify(userRepository, never()).save(any());
    }
}
