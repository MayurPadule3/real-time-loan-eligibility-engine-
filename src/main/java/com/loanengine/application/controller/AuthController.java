package com.loanengine.application.controller;

import com.loanengine.application.dto.LoginRequest;
import com.loanengine.application.dto.LoginResponse;
import com.loanengine.application.dto.RegisterRequest;
import com.loanengine.application.dto.RegisterResponse;
import com.loanengine.application.service.LoginService;
import com.loanengine.application.service.UserRegistrationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginService loginService;
    private final UserRegistrationService userRegistrationService;

    public AuthController(
            LoginService loginService,
            UserRegistrationService userRegistrationService) {

        this.loginService = loginService;
        this.userRegistrationService = userRegistrationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = loginService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response =
                userRegistrationService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}