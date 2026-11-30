package com.loanengine.application.dto;

import com.loanengine.application.entity.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank(message = "First name is required") @Size(max = 100) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 100) String lastName,
        @NotBlank(message = "Email is required") @Email(message = "Please provide a valid email address") @Size(max = 254) String email,
        @NotBlank(message = "Mobile number is required") @Pattern(regexp = "^[+]?\\d{10,15}$", message = "Mobile number must contain 10 to 15 digits, optionally starting with +") String phoneNumber,
        @NotNull(message = "Date of birth is required") @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters") String password,
        Role role,
        String officerRegistrationCode
) {
    // Backward-compatible constructors for existing tests and internal callers.
    public RegisterRequest(String email, String password) {
        this(null, null, email, null, null, password, Role.CUSTOMER, null);
    }
    public RegisterRequest(String email, String password, Role role, String officerRegistrationCode) {
        this(null, null, email, null, null, password, role, officerRegistrationCode);
    }
}
