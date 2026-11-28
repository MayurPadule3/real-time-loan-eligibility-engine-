
package com.loanengine.application.security;

import com.loanengine.application.entity.Role;
import com.loanengine.application.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;

import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtTokenServiceTest {

    private JwtEncoder jwtEncoder;
    private JwtTokenService jwtTokenService;

    private static final String ISSUER =
            "loan-eligibility-engine";

    private static final long EXPIRATION_MS =
            3600000L;

    @BeforeEach
    void setUp() {

        jwtEncoder = mock(JwtEncoder.class);

        jwtTokenService = new JwtTokenService(
                jwtEncoder,
                ISSUER,
                EXPIRATION_MS
        );
    }

    @Test
    void shouldGenerateJwtTokenSuccessfully() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-access-token"));

        String token = jwtTokenService.generateToken(user);

        assertEquals(
                "mock-access-token",
                token
        );

        verify(jwtEncoder, times(1))
                .encode(any(JwtEncoderParameters.class));
    }

    @Test
    void shouldIncludeCorrectIssuerInJwtClaims() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        assertEquals(
                ISSUER,
                claims.getClaim("iss")
        );
    }

    @Test
    void shouldIncludeUserEmailAsSubject() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        assertEquals(
                "customer@example.com",
                claims.getSubject()
        );
    }

    @Test
    void shouldIncludeCustomerRoleInJwtClaims() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        assertEquals(
                "CUSTOMER",
                claims.getClaim("role")
        );
    }

    @Test
    void shouldIncludeLoanOfficerRoleInJwtClaims() {

        User user = createUser(
                "officer@example.com",
                Role.LOAN_OFFICER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        assertEquals(
                "LOAN_OFFICER",
                claims.getClaim("role")
        );
    }

    @Test
    void shouldIncludeAdminRoleInJwtClaims() {

        User user = createUser(
                "admin@example.com",
                Role.ADMIN
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        assertEquals(
                "ADMIN",
                claims.getClaim("role")
        );
    }

    @Test
    void shouldSetIssuedAtClaim() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        Instant beforeGeneration = Instant.now();

        jwtTokenService.generateToken(user);

        Instant afterGeneration = Instant.now();

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        Instant issuedAt =
                captor.getValue()
                        .getClaims()
                        .getIssuedAt();

        assertNotNull(issuedAt);

        assertFalse(
                issuedAt.isBefore(beforeGeneration)
        );

        assertFalse(
                issuedAt.isAfter(afterGeneration)
        );
    }

    @Test
    void shouldSetExpirationClaimCorrectly() {

        User user = createUser(
                "customer@example.com",
                Role.CUSTOMER
        );

        when(jwtEncoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createEncodedJwt("mock-token"));

        jwtTokenService.generateToken(user);

        ArgumentCaptor<JwtEncoderParameters> captor =
                ArgumentCaptor.forClass(
                        JwtEncoderParameters.class
                );

        verify(jwtEncoder)
                .encode(captor.capture());

        JwtClaimsSet claims =
                captor.getValue().getClaims();

        Instant issuedAt =
                claims.getIssuedAt();

        Instant expiresAt =
                claims.getExpiresAt();

        assertNotNull(issuedAt);
        assertNotNull(expiresAt);

        assertEquals(
                EXPIRATION_MS / 1000,
                expiresAt.getEpochSecond()
                        - issuedAt.getEpochSecond()
        );
    }

    @Test
    void shouldReturnExpirationInSeconds() {

        assertEquals(
                3600L,
                jwtTokenService.getExpirationSeconds()
        );
    }

    @Test
    void shouldConvertMillisecondsToSecondsCorrectly() {

        JwtTokenService service =
                new JwtTokenService(
                        jwtEncoder,
                        ISSUER,
                        900000L
                );

        assertEquals(
                900L,
                service.getExpirationSeconds()
        );
    }

    private User createUser(
            String email,
            Role role) {

        return new User(
                email,
                "encoded-password",
                role
        );
    }

    private Jwt createEncodedJwt(
            String tokenValue) {

        Instant now = Instant.now();

        return Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .issuer(ISSUER)
                .subject("customer@example.com")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("role", "CUSTOMER")
                .build();
    }
}
