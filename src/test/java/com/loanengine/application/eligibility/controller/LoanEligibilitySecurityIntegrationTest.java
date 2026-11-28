package com.loanengine.application.eligibility.controller;

import com.loanengine.application.eligibility.dto.EligibilityDecisionHistoryResponse;
import com.loanengine.application.eligibility.model.EligibilityDecision;
import com.loanengine.application.eligibility.model.EligibilityReason;
import com.loanengine.application.eligibility.model.EligibilityResult;
import com.loanengine.application.scoring.CreditRiskCategory;
import com.loanengine.application.security.SecurityConfig;
import com.loanengine.application.service.LoanEligibilityService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

@WebMvcTest(LoanEligibilityController.class)
@Import({
        SecurityConfig.class,
        LoanEligibilitySecurityIntegrationTest.CacheTestConfiguration.class
})
class LoanEligibilitySecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoanEligibilityService loanEligibilityService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean(name = "customUserDetailsService")
    private UserDetailsService userDetailsService;

    @TestConfiguration
    static class CacheTestConfiguration {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager();
        }
    }

    // =====================================================
    // TEST 1: Unauthenticated evaluation request -> 401
    // =====================================================

    @Test
    void shouldReturn401WhenEvaluationRequestIsUnauthenticated()
            throws Exception {

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                "/api/v1/loan-eligibility/100/evaluate"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(loanEligibilityService);
    }

    // =====================================================
    // TEST 2: Unauthenticated history request -> 401
    // =====================================================

    @Test
    void shouldReturn401WhenHistoryRequestIsUnauthenticated()
            throws Exception {

        mockMvc.perform(
                        MockMvcRequestBuilders.get(
                                "/api/v1/loan-eligibility/"
                                        + "loan-applications/100/history"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(loanEligibilityService);
    }

    // =====================================================
    // TEST 3: Customer cannot access eligibility endpoints -> 403
    // =====================================================

    @Test
    void shouldDenyCustomerAccessToEligibilityEndpoints()
            throws Exception {

        var customerJwt = jwt()
                .jwt(token -> token
                        .subject("customer@example.com")
                        .claim("role", "CUSTOMER"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER")
                );

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/loan-eligibility/100/evaluate")
                                .with(customerJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        MockMvcRequestBuilders.get(
                                        "/api/v1/loan-eligibility/"
                                                + "loan-applications/100/history")
                                .with(customerJwt))
                .andExpect(status().isForbidden());

        verifyNoInteractions(loanEligibilityService);
    }

    // =====================================================
    // TEST 4: Loan Officer can access both endpoints -> 200
    // =====================================================

    @Test
    void shouldAllowLoanOfficerToAccessEligibilityEndpoints()
            throws Exception {

        EligibilityResult eligibilityResult =
                new EligibilityResult(
                        EligibilityDecision.APPROVED,
                        List.of(EligibilityReason.ELIGIBLE),
                        new BigDecimal("25.00"),
                        750,
                        CreditRiskCategory.LOW,
                        "1.0"
                );

        EligibilityDecisionHistoryResponse historyResponse =
                new EligibilityDecisionHistoryResponse(
                        100L,
                        List.of()
                );

        when(loanEligibilityService.evaluateLoanEligibility(100L))
                .thenReturn(eligibilityResult);

        when(loanEligibilityService.getEligibilityDecisionHistory(100L))
                .thenReturn(historyResponse);

        var loanOfficerJwt = jwt()
                .jwt(token -> token
                        .subject("officer@example.com")
                        .claim("role", "LOAN_OFFICER"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_LOAN_OFFICER")
                );

        // Evaluate eligibility
        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/loan-eligibility/100/evaluate")
                                .with(loanOfficerJwt))
                .andExpect(status().isOk());

        // Retrieve decision history
        mockMvc.perform(
                        MockMvcRequestBuilders.get(
                                        "/api/v1/loan-eligibility/"
                                                + "loan-applications/100/history")
                                .with(loanOfficerJwt))
                .andExpect(status().isOk());

        verify(loanEligibilityService)
                .evaluateLoanEligibility(100L);

        verify(loanEligibilityService)
                .getEligibilityDecisionHistory(100L);
    }

    // =====================================================
    // TEST 5: Admin can access both endpoints -> 200
    // =====================================================

    @Test
    void shouldAllowAdminToAccessEligibilityEndpoints()
            throws Exception {

        EligibilityResult eligibilityResult =
                new EligibilityResult(
                        EligibilityDecision.APPROVED,
                        List.of(EligibilityReason.ELIGIBLE),
                        new BigDecimal("25.00"),
                        750,
                        CreditRiskCategory.LOW,
                        "1.0"
                );

        EligibilityDecisionHistoryResponse historyResponse =
                new EligibilityDecisionHistoryResponse(
                        100L,
                        List.of()
                );

        when(loanEligibilityService.evaluateLoanEligibility(100L))
                .thenReturn(eligibilityResult);

        when(loanEligibilityService.getEligibilityDecisionHistory(100L))
                .thenReturn(historyResponse);

        var adminJwt = jwt()
                .jwt(token -> token
                        .subject("admin@example.com")
                        .claim("role", "ADMIN"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                );

        // Evaluate eligibility
        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/loan-eligibility/100/evaluate")
                                .with(adminJwt))
                .andExpect(status().isOk());

        // Retrieve decision history
        mockMvc.perform(
                        MockMvcRequestBuilders.get(
                                        "/api/v1/loan-eligibility/"
                                                + "loan-applications/100/history")
                                .with(adminJwt))
                .andExpect(status().isOk());

        verify(loanEligibilityService)
                .evaluateLoanEligibility(100L);

        verify(loanEligibilityService)
                .getEligibilityDecisionHistory(100L);
    }
}