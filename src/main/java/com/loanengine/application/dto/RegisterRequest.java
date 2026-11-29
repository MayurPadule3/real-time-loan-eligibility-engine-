package com.loanengine.application.dto;

import com.loanengine.application.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(
                min = 8,
                max = 72,
                message = "Password must be between 8 and 72 characters"
        )
        String password,

        Role role,

        String officerRegistrationCode

) {

        /**
         * Backward-compatible constructor for existing Customer registration tests
         * and callers that provide only email and password.
         */
        public RegisterRequest(String email, String password) {
                this(email, password, Role.CUSTOMER, null);
        }
}