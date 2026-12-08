package org.ikigaidigital.service.impl;

import org.ikigaidigital.dto.service.DatedTimeDeposit;
import org.ikigaidigital.service.InterestCalculator;
import org.ikigaidigital.utils.TimeDepositCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InterestCalculatorImplTest {

    private static final LocalDate OPENED_DATE = LocalDate.of(2024, 1, 1);

    private final InterestCalculator interestCalculator =
            new InterestCalculatorImpl(new TimeDepositCalculator());

    @Test
    void appliesInterestAndSetsLastInterestAppliedDate() {

        DatedTimeDeposit deposit = new DatedTimeDeposit(
                1, "basic", new BigDecimal("1000.00"), OPENED_DATE, null);
        LocalDate asOfDate = OPENED_DATE.plusDays(31);

        interestCalculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualByComparingTo("1000.83");
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void zeroInterestDoesNotOverwritePreviousInterestDate() {

        LocalDate previousDate = LocalDate.of(2023, 12, 1);
        DatedTimeDeposit deposit = new DatedTimeDeposit(
                2, "student", new BigDecimal("1000.00"), OPENED_DATE, previousDate);

        interestCalculator.updateBalance(List.of(deposit), OPENED_DATE.plusDays(400));

        assertThat(deposit.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(previousDate);
    }

    @Test
    void depositOpenedInTheFutureEarnsNothing() {

        DatedTimeDeposit deposit = new DatedTimeDeposit(
                3, "basic", new BigDecimal("1000.00"), OPENED_DATE, null);

        interestCalculator.updateBalance(List.of(deposit), OPENED_DATE.minusDays(1));

        assertThat(deposit.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(deposit.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void tinyBalanceRoundsAddedInterestToZeroWhilePreservingCalculatorDate() {

        DatedTimeDeposit deposit = new DatedTimeDeposit(
                4, "basic", new BigDecimal("0.01"), OPENED_DATE, null);
        LocalDate asOfDate = OPENED_DATE.plusDays(31);

        interestCalculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualByComparingTo("0.01");
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }
}
