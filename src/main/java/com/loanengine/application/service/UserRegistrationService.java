package com.loanengine.application.service;

import com.loanengine.application.dto.RegisterRequest;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;
import com.loanengine.application.exception.EmailAlreadyRegisteredException;
import com.loanengine.application.repository.CustomerRepository;
import com.loanengine.application.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public UserRegistrationService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new customer account.
     *
     * 1. Normalize email.
     * 2. Check duplicate user.
     * 3. Hash password.
     * 4. Create User.
     * 5. Automatically create Customer profile using same email.
     *
     * User and Customer are created inside the same transaction.
     */
    @Transactional
    public RegisterResponse registerUser(RegisterRequest request) {

        String normalizedEmail = request.email()
                .trim()
                .toLowerCase();

        // Check whether account already exists.
        if (userRepository.existsByEmail(normalizedEmail)) {

            throw new EmailAlreadyRegisteredException(
                    "An account with this email already exists"
            );
        }

        // Encode password before saving.
        String hashedPassword = passwordEncoder.encode(
                request.password()
        );

        // Create CUSTOMER account.
        User user = new User(
                normalizedEmail,
                hashedPassword,
                Role.CUSTOMER
        );

        User savedUser = userRepository.save(user);

        /*
         * Automatically create customer profile.
         *
         * Customer registration only requires email and password.
         * Personal information can be completed later.
         */
        if (!customerRepository.existsByEmail(normalizedEmail)) {

            Customer customer = new Customer(
                    null,
                    null,
                    normalizedEmail,
                    null,
                    null
            );

            customerRepository.save(customer);
        }

        // Return response without password.
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.getCreatedAt()
        );
    }
}