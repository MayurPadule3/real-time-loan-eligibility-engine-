
package com.loanengine.application.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationConverterTest {

    private JwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        converter = new SecurityConfig()
                .jwtAuthenticationConverter();
    }

    @Test
    void shouldConvertCustomerRoleToRoleCustomer() {

        Jwt jwt = createJwt(
                "customer@example.com",
                "CUSTOMER"
        );

        Authentication authentication =
                converter.convert(jwt);

        assertNotNull(authentication);

        assertEquals(
                "customer@example.com",
                authentication.getName()
        );

        assertTrue(authentication.getAuthorities()
                .contains(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER")
                ));
    }

    @Test
    void shouldConvertLoanOfficerRoleCorrectly() {

        Jwt jwt = createJwt(
                "officer@example.com",
                "LOAN_OFFICER"
        );

        Authentication authentication =
                converter.convert(jwt);

        assertNotNull(authentication);

        assertTrue(authentication.getAuthorities()
                .contains(
                        new SimpleGrantedAuthority("ROLE_LOAN_OFFICER")
                ));
    }

    @Test
    void shouldConvertAdminRoleCorrectly() {

        Jwt jwt = createJwt(
                "admin@example.com",
                "ADMIN"
        );

        Authentication authentication =
                converter.convert(jwt);

        assertNotNull(authentication);

        assertTrue(authentication.getAuthorities()
                .contains(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                ));
    }

    @Test
    void shouldNotGrantRoleWhenRoleClaimIsMissing() {

        Jwt jwt = createJwtWithoutRole(
                "user@example.com"
        );

        Authentication authentication =
                converter.convert(jwt);

        assertNotNull(authentication);

        assertFalse(
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .startsWith("ROLE_")
                        ),
                "JWT without role claim must not receive a role authority"
        );
    }

    private Jwt createJwt(
            String subject,
            String role) {

        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(subject)
                .claim("role", role)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }

    private Jwt createJwtWithoutRole(
            String subject) {

        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }
}
