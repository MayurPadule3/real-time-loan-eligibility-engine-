package com.loanengine.application.service;

import com.loanengine.application.dto.RegisterRequest;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.EmailAlreadyRegisteredException;
import com.loanengine.application.exception.InvalidRegistrationException;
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
    private final PasswordEncoder passwordEncoder;

    @Value("${app.registration.loan-officer-code:}")
    private String configuredLoanOfficerCode;

    public UserRegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterResponse registerUser(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException("An account with this email already exists");
        }

        Role requestedRole = request.role() == null ? Role.CUSTOMER : request.role();
        if (requestedRole == Role.ADMIN) {
            throw new InvalidRegistrationException("Admin accounts cannot be created through public registration");
        }
        if (requestedRole == Role.LOAN_OFFICER && !isValidOfficerCode(request.officerRegistrationCode())) {
            throw new InvalidRegistrationException("Invalid Loan Officer invitation code");
        }

        String hashedPassword = passwordEncoder.encode(request.password());
        User user = new User(normalizedEmail, hashedPassword, requestedRole);
        User savedUser = userRepository.save(user);

        return new RegisterResponse(savedUser.getId(), savedUser.getEmail(), savedUser.getRole(), savedUser.getCreatedAt());
    }

    private boolean isValidOfficerCode(String suppliedCode) {
        if (configuredLoanOfficerCode == null || configuredLoanOfficerCode.isBlank()
                || suppliedCode == null || suppliedCode.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                configuredLoanOfficerCode.getBytes(StandardCharsets.UTF_8),
                suppliedCode.getBytes(StandardCharsets.UTF_8)
        );
    }
}
