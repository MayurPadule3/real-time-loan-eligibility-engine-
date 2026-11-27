package com.loanengine.application.dto;

import com.loanengine.application.entity.Role;

import java.time.LocalDateTime;

public record RegisterResponse(
        Long id,
        String email,
        Role role,
        LocalDateTime createdAt
) {
}