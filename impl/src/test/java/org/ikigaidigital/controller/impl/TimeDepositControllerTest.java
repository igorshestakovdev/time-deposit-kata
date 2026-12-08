package org.ikigaidigital.controller.impl;

import org.ikigaidigital.config.SecurityConfig;
import org.ikigaidigital.config.security.RestAccessDeniedHandler;
import org.ikigaidigital.config.security.RestAuthenticationEntryPoint;
import org.ikigaidigital.dto.service.GetTimeDepositsResult;
import org.ikigaidigital.dto.service.TimeDepositDetails;
import org.ikigaidigital.dto.service.UpdateBalancesCommand;
import org.ikigaidigital.dto.service.UpdateBalancesResult;
import org.ikigaidigital.dto.service.UpdatedTimeDeposit;
import org.ikigaidigital.dto.service.WithdrawalDetails;
import org.ikigaidigital.exception.ApiErrorWriter;
import org.ikigaidigital.exception.GlobalExceptionHandler;
import org.ikigaidigital.service.TimeDepositService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TimeDepositControllerImpl.class)
@Import({GlobalExceptionHandler.class, ApiErrorWriter.class, SecurityConfig.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class TimeDepositControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TimeDepositService timeDepositService;

    @Test
    void getTimeDepositsWithoutCredentialsReturnsUnauthorized() throws Exception {

        mockMvc.perform(get("/api/time-deposits"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"time-deposit-kata\""))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void getTimeDepositsAsViewerReturnsDeposits() throws Exception {

        when(timeDepositService.getTimeDeposits()).thenReturn(new GetTimeDepositsResult(List.of(
                new TimeDepositDetails(1, "basic", new BigDecimal("1000.83"), LocalDate.of(2026, 10, 1), TODAY,
                        List.of(new WithdrawalDetails(10, new BigDecimal("250.00"), LocalDate.of(2026, 11, 15)))))));

        mockMvc.perform(get("/api/time-deposits")
                        .header("X-Request-Id", "test-request-1")
                        .with(httpBasic("viewer", "viewer")))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "test-request-1"))
                .andExpect(jsonPath("$.timeDeposits", hasSize(1)))
                .andExpect(jsonPath("$.timeDeposits[0].id").value(1))
                .andExpect(jsonPath("$.timeDeposits[0].planType").value("basic"))
                .andExpect(jsonPath("$.timeDeposits[0].balance").value(1000.83))
                .andExpect(jsonPath("$.timeDeposits[0].withdrawals[0].amount").value(250.00));
    }

    @Test
    void updateBalancesAsViewerReturnsForbidden() throws Exception {

        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .with(httpBasic("viewer", "viewer")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void updateBalancesAsOperatorPassesDateToService() throws Exception {

        when(timeDepositService.updateBalances(new UpdateBalancesCommand(TODAY))).thenReturn(
                new UpdateBalancesResult(TODAY, List.of(
                        new UpdatedTimeDeposit(1, "basic", new BigDecimal("1000.83"), TODAY))));

        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .param("date", "2026-12-07")
                        .with(httpBasic("operator", "operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asOfDate").value("2026-12-07"))
                .andExpect(jsonPath("$.timeDeposits[0].balance").value(1000.83));

        verify(timeDepositService).updateBalances(new UpdateBalancesCommand(TODAY));
    }

    @Test
    void updateBalancesAsOperatorWithoutDatePassesNullToService() throws Exception {

        when(timeDepositService.updateBalances(new UpdateBalancesCommand(null))).thenReturn(
                new UpdateBalancesResult(TODAY, List.of()));

        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .with(httpBasic("operator", "operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asOfDate").value("2026-12-07"))
                .andExpect(jsonPath("$.timeDeposits", hasSize(0)));

        verify(timeDepositService).updateBalances(new UpdateBalancesCommand(null));
    }

    @Test
    void unknownPathAsViewerReturnsNotFound() throws Exception {

        mockMvc.perform(get("/api/does-not-exist")
                        .with(httpBasic("viewer", "viewer")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void unsupportedMethodAsViewerReturnsMethodNotAllowed() throws Exception {

        mockMvc.perform(get("/api/time-deposits/update-balances")
                        .with(httpBasic("viewer", "viewer")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void unsupportedAcceptHeaderAsViewerReturnsNotAcceptable() throws Exception {

        when(timeDepositService.getTimeDeposits()).thenReturn(new GetTimeDepositsResult(List.of()));

        mockMvc.perform(get("/api/time-deposits")
                        .accept(MediaType.APPLICATION_XML)
                        .with(httpBasic("viewer", "viewer")))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void updateBalancesWithInvalidDateReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/time-deposits/update-balances")
                        .param("date", "not-a-date")
                        .with(httpBasic("operator", "operator")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.detail").value("Invalid value for parameter 'date'"));
    }
}
