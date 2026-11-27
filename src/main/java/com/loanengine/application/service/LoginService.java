package com.loanengine.application.service;

import com.loanengine.application.dto.LoginRequest;
import com.loanengine.application.dto.LoginResponse;
import com.loanengine.application.entity.User;
import com.loanengine.application.repository.UserRepository;
import com.loanengine.application.security.JwtTokenService;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;

    public LoginService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtTokenService jwtTokenService) {

        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        normalizedEmail,
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow();

        String accessToken = jwtTokenService.generateToken(user);

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtTokenService.getExpirationSeconds(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}