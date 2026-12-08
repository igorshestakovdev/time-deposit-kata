package org.ikigaidigital.utils;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositCalculatorTest {

    private static final LocalDate OPENED_DATE = LocalDate.of(2024, 1, 1);

    private final TimeDepositCalculator calculator = new TimeDepositCalculator();

    @Test
    void basicPlanEarnsOnePercentAfterThirtyDays() {

        LocalDate asOfDate = OPENED_DATE.plusDays(31);
        TimeDeposit deposit = new TimeDeposit(1, "basic", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(1000.83);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void basicPlanEarnsNothingAtExactlyThirtyDays() {

        TimeDeposit deposit = new TimeDeposit(2, "basic", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), OPENED_DATE.plusDays(30));

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
        assertThat(deposit.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void studentPlanEarnsThreePercentBetweenThirtyAndThreeHundredSixtyFiveDays() {

        LocalDate asOfDate = OPENED_DATE.plusDays(31);
        TimeDeposit deposit = new TimeDeposit(3, "student", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(1002.50);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void studentPlanStillEarnsInterestAtThreeHundredSixtyFiveDays() {

        LocalDate asOfDate = OPENED_DATE.plusDays(365);
        TimeDeposit deposit = new TimeDeposit(4, "student", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(1002.50);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void studentPlanStopsEarningAtThreeHundredSixtySixDays() {

        TimeDeposit deposit = new TimeDeposit(5, "student", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), OPENED_DATE.plusDays(366));

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
        assertThat(deposit.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void premiumPlanEarnsNothingAtExactlyFortyFiveDays() {

        TimeDeposit deposit = new TimeDeposit(6, "premium", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), OPENED_DATE.plusDays(45));

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
        assertThat(deposit.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void premiumPlanEarnsFivePercentAfterFortyFiveDays() {

        LocalDate asOfDate = OPENED_DATE.plusDays(46);
        TimeDeposit deposit = new TimeDeposit(7, "premium", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(1004.17);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void unknownPlansEarnNothing() {

        TimeDeposit unknown = new TimeDeposit(8, "supersaver", 1000.00, OPENED_DATE);

        calculator.updateBalance(List.of(unknown), OPENED_DATE.plusDays(100));

        assertThat(unknown.getBalance()).isEqualTo(1000.00);
        assertThat(unknown.getLastInterestAppliedDate()).isNull();
    }

    @Test
    void interestIsRoundedHalfUpToTwoDecimals() {

        LocalDate asOfDate = OPENED_DATE.plusDays(31);
        TimeDeposit deposit = new TimeDeposit(9, "basic", 6.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(6.01);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }

    @Test
    void starterScenarioBasicPlanAfterFortyFiveDays() {

        LocalDate asOfDate = LocalDate.of(2024, 2, 15);
        TimeDeposit deposit = new TimeDeposit(1, "basic", 1234567.00, OPENED_DATE);

        calculator.updateBalance(List.of(deposit), asOfDate);

        assertThat(deposit.getBalance()).isEqualTo(1235595.81);
        assertThat(deposit.getLastInterestAppliedDate()).isEqualTo(asOfDate);
    }
}
