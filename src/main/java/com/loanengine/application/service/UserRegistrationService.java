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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class UserRegistrationService {
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    @Value("${app.registration.loan-officer-code:}") private String configuredLoanOfficerCode;

    public UserRegistrationService(UserRepository userRepository, CustomerRepository customerRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse registerUser(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail) || customerRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException("An account with this email already exists");
        }
        if (isBlank(request.firstName()) || isBlank(request.lastName()) || isBlank(request.phoneNumber()) || request.dateOfBirth() == null) {
            throw new InvalidRegistrationException("First name, last name, mobile number and date of birth are required");
        }
        Role requestedRole = request.role() == null ? Role.CUSTOMER : request.role();
        if (requestedRole == Role.ADMIN) throw new InvalidRegistrationException("Admin accounts cannot be created through public registration");
        if (requestedRole == Role.LOAN_OFFICER && !isValidOfficerCode(request.officerRegistrationCode())) {
            throw new InvalidRegistrationException("Invalid Loan Officer invitation code");
        }
        String normalizedPhone = request.phoneNumber().trim();
        String hashedPassword = passwordEncoder.encode(request.password());
        User user = new User(normalizedEmail, hashedPassword, requestedRole, request.firstName().trim(), request.lastName().trim(), normalizedPhone, request.dateOfBirth());
        User savedUser = userRepository.save(user);
        if (requestedRole == Role.CUSTOMER) {
            customerRepository.save(new Customer(request.firstName().trim(), request.lastName().trim(), normalizedEmail, normalizedPhone, request.dateOfBirth()));
        }
        return new RegisterResponse(savedUser.getId(), savedUser.getEmail(), savedUser.getRole(), savedUser.getCreatedAt());
    }

    private boolean isBlank(String value) { return value == null || value.isBlank(); }
    private boolean isValidOfficerCode(String suppliedCode) {
        if (configuredLoanOfficerCode == null || configuredLoanOfficerCode.isBlank() || suppliedCode == null || suppliedCode.isBlank()) return false;
        return MessageDigest.isEqual(configuredLoanOfficerCode.getBytes(StandardCharsets.UTF_8), suppliedCode.getBytes(StandardCharsets.UTF_8));
    }
}
