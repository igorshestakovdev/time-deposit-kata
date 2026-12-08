package org.ikigaidigital.service.impl;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.ikigaidigital.dto.repository.StoredTimeDepositData;
import org.ikigaidigital.dto.repository.StoredWithdrawalData;
import org.ikigaidigital.dto.repository.TimeDepositBalanceUpdate;
import org.ikigaidigital.dto.repository.TimeDepositForUpdateData;
import org.ikigaidigital.dto.service.GetTimeDepositsResult;
import org.ikigaidigital.dto.service.UpdateBalancesCommand;
import org.ikigaidigital.dto.service.UpdateBalancesResult;
import org.ikigaidigital.repository.TimeDepositRepository;
import org.ikigaidigital.service.InterestCalculator;
import org.ikigaidigital.service.TimeDepositService;
import org.ikigaidigital.utils.TimeDepositCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimeDepositServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Mock
    private TimeDepositRepository timeDepositRepository;

    private SimpleMeterRegistry meterRegistry;
    private TimeDepositService timeDepositService;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC);
        meterRegistry = new SimpleMeterRegistry();
        timeDepositService = new TimeDepositServiceImpl(timeDepositRepository,
                new InterestCalculatorImpl(new TimeDepositCalculator()), clock, meterRegistry);
    }

    @Test
    void updateBalancesDefaultsToToday() {

        when(timeDepositRepository.findAllForUpdate()).thenReturn(List.of(
                depositForUpdate(1, "basic", "1000.00", LocalDate.of(2026, 10, 1))));

        UpdateBalancesResult result = timeDepositService.updateBalances(new UpdateBalancesCommand(null));
        ArgumentCaptor<List<TimeDepositBalanceUpdate>> captor = updatesCaptor();

        verify(timeDepositRepository).updateBalances(captor.capture());
        assertThat(result.getAsOfDate()).isEqualTo(TODAY);
        assertThat(result.getTimeDeposits()).hasSize(1);
        assertThat(result.getTimeDeposits().get(0).getBalance()).isEqualByComparingTo("1000.83");
        assertThat(result.getTimeDeposits().get(0).getLastInterestAppliedDate()).isEqualTo(TODAY);
        assertThat(captor.getValue().get(0).getBalance()).isEqualByComparingTo("1000.83");
        assertThat(captor.getValue().get(0).getLastInterestAppliedDate()).isEqualTo(TODAY);
        assertThat(meterRegistry.get("time.deposit.balances.updated")
                .tag("planType", "basic").counter().count()).isEqualTo(1.0);
    }

    @Test
    void updateBalancesUsesProvidedDateAndSkipsYoungDeposits() {

        LocalDate asOfDate = LocalDate.of(2026, 10, 15);

        when(timeDepositRepository.findAllForUpdate()).thenReturn(List.of(
                depositForUpdate(1, "basic", "1000.00", LocalDate.of(2026, 10, 1))));

        UpdateBalancesResult result = timeDepositService.updateBalances(new UpdateBalancesCommand(asOfDate));
        ArgumentCaptor<List<TimeDepositBalanceUpdate>> captor = updatesCaptor();

        verify(timeDepositRepository).updateBalances(captor.capture());
        assertThat(result.getAsOfDate()).isEqualTo(asOfDate);
        assertThat(captor.getValue().get(0).getBalance()).isEqualByComparingTo("1000.00");
        assertThat(captor.getValue().get(0).getLastInterestAppliedDate()).isNull();
        assertThat(meterRegistry.find("time.deposit.balances.updated").counter()).isNull();
    }

    @Test
    void updateBalancesWithNullCommandDefaultsToToday() {

        when(timeDepositRepository.findAllForUpdate()).thenReturn(List.of(
                depositForUpdate(1, "basic", "1000.00", LocalDate.of(2026, 10, 1))));

        UpdateBalancesResult result = timeDepositService.updateBalances(null);

        assertThat(result.getAsOfDate()).isEqualTo(TODAY);
        assertThat(result.getTimeDeposits()).hasSize(1);
        assertThat(result.getTimeDeposits().get(0).getBalance()).isEqualByComparingTo("1000.83");
    }

    @Test
    void recordAppliedInterestNormalizesUnknownAndNullPlanTypesToOther() {

        Clock clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC);
        InterestCalculator customCalculator = (deposits, asOfDate) -> deposits.forEach(deposit -> {

            deposit.setBalance(deposit.getBalance().add(BigDecimal.ONE));
            deposit.setLastInterestAppliedDate(asOfDate);
        });
        TimeDepositService customService = new TimeDepositServiceImpl(
                timeDepositRepository, customCalculator, clock, meterRegistry);

        when(timeDepositRepository.findAllForUpdate()).thenReturn(List.of(
                depositForUpdate(1, "supersaver", "1000.00", LocalDate.of(2026, 10, 1)),
                depositForUpdate(2, null, "500.00", LocalDate.of(2026, 10, 1))));

        customService.updateBalances(new UpdateBalancesCommand(TODAY));

        assertThat(meterRegistry.get("time.deposit.balances.updated")
                .tag("planType", "other").counter().count()).isEqualTo(2.0);
    }

    @Test
    void getTimeDepositsMapsStoredDataWithWithdrawals() {

        when(timeDepositRepository.findAll()).thenReturn(List.of(
                new StoredTimeDepositData(1, "basic", new BigDecimal("1000.83"), LocalDate.of(2026, 10, 1), TODAY,
                        List.of(new StoredWithdrawalData(10, new BigDecimal("250.00"), LocalDate.of(2026, 11, 15))))));

        GetTimeDepositsResult result = timeDepositService.getTimeDeposits();

        assertThat(result.getTimeDeposits()).hasSize(1);
        assertThat(result.getTimeDeposits().get(0).getId()).isEqualTo(1);
        assertThat(result.getTimeDeposits().get(0).getBalance()).isEqualByComparingTo("1000.83");
        assertThat(result.getTimeDeposits().get(0).getWithdrawals()).hasSize(1);
        assertThat(result.getTimeDeposits().get(0).getWithdrawals().get(0).getAmount()).isEqualByComparingTo("250.00");
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<List<TimeDepositBalanceUpdate>> updatesCaptor() {

        return ArgumentCaptor.forClass(List.class);
    }

    private TimeDepositForUpdateData depositForUpdate(int id, String planType, String balance,
                                                       LocalDate openedDate) {

        return new TimeDepositForUpdateData(id, planType, new BigDecimal(balance), openedDate, null);
    }
}
