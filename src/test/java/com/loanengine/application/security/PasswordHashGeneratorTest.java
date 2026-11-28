package com.loanengine.application.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordHashGeneratorTest {

    @Test
    void generatePasswordHash() {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "LoanOfficer@123";

        String encodedPassword = encoder.encode(password);

        System.out.println("GENERATED BCRYPT HASH: " + encodedPassword);
    }
}