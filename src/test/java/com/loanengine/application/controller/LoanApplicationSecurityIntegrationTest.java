package com.loanengine.application.controller;

import com.loanengine.application.dto.LoanApplicationRequest;
import com.loanengine.application.dto.LoanApplicationResponse;
import com.loanengine.application.entity.Customer;
import com.loanengine.application.entity.LoanStatus;
import com.loanengine.application.security.CustomerOwnershipService;
import com.loanengine.application.security.SecurityConfig;
import com.loanengine.application.service.LoanApplicationService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LoanApplicationController.class)
@Import({
        SecurityConfig.class,
        LoanApplicationSecurityIntegrationTest.CacheTestConfiguration.class
})
class LoanApplicationSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoanApplicationService loanApplicationService;

    @MockitoBean
    private CustomerOwnershipService customerOwnershipService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean(name = "customUserDetailsService")
    private UserDetailsService userDetailsService;


    // =====================================================
    // TEST CACHE CONFIGURATION
    // =====================================================

    @TestConfiguration
    static class CacheTestConfiguration {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }


    // =====================================================
    // COMMON VALID REQUEST BODY
    // =====================================================

    private String validRequestBody() {

        return """
                {
                    "loanAmount": 500000.00,
                    "interestRate": 10.50,
                    "tenureMonths": 60,
                    "loanPurpose": "Home renovation"
                }
                """;
    }


    // =====================================================
    // COMMON MOCK RESPONSE
    // =====================================================

    private LoanApplicationResponse createResponse() {

        return new LoanApplicationResponse(
                100L,
                1L,
                BigDecimal.valueOf(500000.00),
                BigDecimal.valueOf(10.50),
                60,
                "Home renovation",
                LoanStatus.PENDING,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }


    // =====================================================
    // 1. UNAUTHENTICATED USER - POST
    // EXPECTED: 401 UNAUTHORIZED
    // =====================================================

    @Test
    void shouldRejectUnauthenticatedUser() throws Exception {

        mockMvc.perform(
                        post("/api/v1/loan-applications/my")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody())
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }


    // =====================================================
    // 2. CUSTOMER - POST
    // EXPECTED: 201 CREATED
    // =====================================================

    @Test
    void shouldAllowCustomerToCreateOwnLoanApplication() throws Exception {

        Customer customer = mock(Customer.class);

        when(customer.getId()).thenReturn(1L);

        when(customerOwnershipService.getCurrentCustomer())
                .thenReturn(customer);

        when(loanApplicationService.createLoanApplication(
                any(LoanApplicationRequest.class)
        ))
                .thenReturn(createResponse());

        mockMvc.perform(
                        post("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("customer@test.com")
                                                .claim("role", "CUSTOMER"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_CUSTOMER")
                                        )
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.loanAmount").value(500000.00))
                .andExpect(jsonPath("$.loanPurpose").value("Home renovation"));

        verify(customerOwnershipService, times(1))
                .getCurrentCustomer();

        verify(loanApplicationService, times(1))
                .createLoanApplication(any(LoanApplicationRequest.class));
    }


    // =====================================================
    // 3. LOAN OFFICER - POST
    // EXPECTED: 403 FORBIDDEN
    // =====================================================

    @Test
    void shouldDenyLoanOfficerAccessToCustomerEndpoint() throws Exception {

        mockMvc.perform(
                        post("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("officer@test.com")
                                                .claim("role", "LOAN_OFFICER"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_LOAN_OFFICER")
                                        )
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }


    // =====================================================
    // 4. ADMIN - POST
    // EXPECTED: 403 FORBIDDEN
    // =====================================================

    @Test
    void shouldDenyAdminAccessToCustomerEndpoint() throws Exception {

        mockMvc.perform(
                        post("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("admin@test.com")
                                                .claim("role", "ADMIN"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_ADMIN")
                                        )
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }


    // =====================================================
    // 5. UNAUTHENTICATED USER - GET
    // EXPECTED: 401 UNAUTHORIZED
    // =====================================================

    @Test
    void shouldRejectUnauthenticatedUserWhenGettingOwnApplications()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/loan-applications/my")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }


    // =====================================================
    // 6. CUSTOMER - GET
    // EXPECTED: 200 OK
    // =====================================================

    @Test
    void shouldAllowCustomerToGetOwnLoanApplications()
            throws Exception {

        Customer customer = mock(Customer.class);

        when(customer.getId()).thenReturn(1L);

        when(customerOwnershipService.getCurrentCustomer())
                .thenReturn(customer);

        when(loanApplicationService.getLoanApplicationsByCustomerId(1L))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(
                        get("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("customer@test.com")
                                                .claim("role", "CUSTOMER"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_CUSTOMER")
                                        )
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].customerId").value(1))
                .andExpect(jsonPath("$[0].loanAmount").value(500000.00))
                .andExpect(jsonPath("$[0].loanPurpose").value("Home renovation"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        verify(customerOwnershipService, times(1))
                .getCurrentCustomer();

        verify(loanApplicationService, times(1))
                .getLoanApplicationsByCustomerId(1L);

        verifyNoMoreInteractions(customerOwnershipService);
    }


    // =====================================================
    // 7. LOAN OFFICER - GET
    // EXPECTED: 403 FORBIDDEN
    // =====================================================

    @Test
    void shouldDenyLoanOfficerWhenGettingCustomerApplications()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("officer@test.com")
                                                .claim("role", "LOAN_OFFICER"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_LOAN_OFFICER")
                                        )
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }


    // =====================================================
    // 8. ADMIN - GET
    // EXPECTED: 403 FORBIDDEN
    // =====================================================

    @Test
    void shouldDenyAdminWhenGettingCustomerApplications()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/loan-applications/my")
                                .with(jwt()
                                        .jwt(token -> token
                                                .subject("admin@test.com")
                                                .claim("role", "ADMIN"))
                                        .authorities(
                                                new SimpleGrantedAuthority("ROLE_ADMIN")
                                        )
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(loanApplicationService);
        verifyNoInteractions(customerOwnershipService);
    }
}