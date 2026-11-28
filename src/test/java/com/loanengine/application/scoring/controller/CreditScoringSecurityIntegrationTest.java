
package com.loanengine.application.scoring.controller;

import com.loanengine.application.entity.CreditProfile;
import com.loanengine.application.security.CustomerOwnershipService;
import com.loanengine.application.security.SecurityConfig;
import com.loanengine.application.scoring.CreditScoreResult;
import com.loanengine.application.scoring.service.CreditScoringService;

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
import org.springframework.test.web.servlet.result.MockMvcResultHandlers;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(CreditScoringController.class)
@Import({
        SecurityConfig.class,
        CreditScoringSecurityIntegrationTest.CacheTestConfiguration.class
})
class CreditScoringSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreditScoringService creditScoringService;

    @MockitoBean(name = "customerOwnershipService")
    private CustomerOwnershipService customerOwnershipService;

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
    // TEST 1: Unauthenticated request -> 401 Unauthorized
    // =====================================================

    @Test
    void shouldReturn401WhenUserIsUnauthenticated() throws Exception {

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                "/api/v1/credit-scores/customer/1"))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());

        verifyNoInteractions(creditScoringService);
    }

    // =====================================================
    // TEST 2: Customer accessing own credit score -> 200 OK
    // =====================================================

    @Test
    void shouldAllowCustomerToAccessOwnCreditScore() throws Exception {

        CreditProfile profile = mock(CreditProfile.class);

        when(customerOwnershipService.isCurrentCustomer(1L))
                .thenReturn(true);

        when(creditScoringService.getLatestCreditProfile(1L))
                .thenReturn(profile);

        when(creditScoringService.calculateCreditScore(profile))
                .thenReturn(mock(CreditScoreResult.class));

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/credit-scores/customer/1")
                                .with(jwt().jwt(token -> token
                                        .subject("customer@example.com")
                                        .claim("role", "CUSTOMER"))))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(MockMvcResultMatchers.status().isOk());

        verify(customerOwnershipService)
                .isCurrentCustomer(1L);

        verify(creditScoringService)
                .getLatestCreditProfile(1L);

        verify(creditScoringService)
                .calculateCreditScore(profile);
    }

    // =====================================================
    // TEST 3: Customer accessing another customer's score
    //         -> 403 Forbidden
    // =====================================================

    @Test
    void shouldReturn403WhenCustomerAccessesAnotherCustomerScore()
            throws Exception {

        when(customerOwnershipService.isCurrentCustomer(2L))
                .thenReturn(false);

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/credit-scores/customer/2")
                                .with(jwt().jwt(token -> token
                                        .subject("customer@example.com")
                                        .claim("role", "CUSTOMER"))))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(MockMvcResultMatchers.status().isForbidden());

        verify(customerOwnershipService)
                .isCurrentCustomer(2L);

        verifyNoInteractions(creditScoringService);
    }

    // =====================================================
    // TEST 4: Loan Officer accessing credit score -> 200 OK
    // =====================================================

    @Test
    void shouldAllowLoanOfficerToAccessCreditScore() throws Exception {

        CreditProfile profile = mock(CreditProfile.class);

        when(creditScoringService.getLatestCreditProfile(2L))
                .thenReturn(profile);

        when(creditScoringService.calculateCreditScore(profile))
                .thenReturn(mock(CreditScoreResult.class));

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/credit-scores/customer/2")
                                .with(jwt().jwt(token -> token
                                                .subject("officer@example.com")
                                                .claim("role", "LOAN_OFFICER"))
                                        .authorities(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_LOAN_OFFICER"
                                                )
                                        )))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(MockMvcResultMatchers.status().isOk());

        verify(creditScoringService)
                .getLatestCreditProfile(2L);

        verify(creditScoringService)
                .calculateCreditScore(profile);
    }

    // =====================================================
    // TEST 5: Admin accessing credit score -> 200 OK
    // =====================================================

    @Test
    void shouldAllowAdminToAccessCreditScore() throws Exception {

        CreditProfile profile = mock(CreditProfile.class);

        when(creditScoringService.getLatestCreditProfile(2L))
                .thenReturn(profile);

        when(creditScoringService.calculateCreditScore(profile))
                .thenReturn(mock(CreditScoreResult.class));

        mockMvc.perform(
                        MockMvcRequestBuilders.post(
                                        "/api/v1/credit-scores/customer/2")
                                .with(jwt().jwt(token -> token
                                                .subject("admin@example.com")
                                                .claim("role", "ADMIN"))
                                        .authorities(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_ADMIN"
                                                )
                                        )))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(MockMvcResultMatchers.status().isOk());

        verify(creditScoringService)
                .getLatestCreditProfile(2L);

        verify(creditScoringService)
                .calculateCreditScore(profile);
    }
}
