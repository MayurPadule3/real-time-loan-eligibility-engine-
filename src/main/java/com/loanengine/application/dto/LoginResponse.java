package com.loanengine.application.dto;

public record LoginResponse(

        String accessToken,

        String tokenType,

        long expiresIn,

        String email,

        String role

) {
}