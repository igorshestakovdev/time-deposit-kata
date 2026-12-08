package org.ikigaidigital.repository.impl;

import org.ikigaidigital.config.JooqConfig;
import org.ikigaidigital.dto.repository.StoredTimeDepositData;
import org.ikigaidigital.dto.repository.TimeDepositBalanceUpdate;
import org.ikigaidigital.dto.repository.TimeDepositForUpdateData;
import org.ikigaidigital.repository.TimeDepositRepository;
import org.ikigaidigital.repository.impl.jooq.tables.records.TimedepositsRecord;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jooq.JooqTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.ikigaidigital.repository.impl.jooq.Tables.TIMEDEPOSITS;
import static org.ikigaidigital.repository.impl.jooq.Tables.WITHDRAWALS;

@JooqTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
@Import({TimeDepositRepositoryImpl.class, JooqConfig.class})
@ActiveProfiles("test")
class TimeDepositRepositoryTest {

    @Autowired
    private TimeDepositRepository timeDepositRepository;

    @Autowired
    private DSLContext dsl;

    @Test
    void findAllReturnsDepositsWithWithdrawalsOrderedById() {

        insertDeposit(2, "student", "500.00", LocalDate.of(2026, 9, 1));
        insertDeposit(1, "basic", "1000.00", LocalDate.of(2026, 10, 1));
        insertWithdrawal(10, 1, "250.00", LocalDate.of(2026, 11, 15));
        insertWithdrawal(5, 1, "100.00", LocalDate.of(2026, 11, 1));

        List<StoredTimeDepositData> deposits = timeDepositRepository.findAll();

        assertThat(deposits).hasSize(2);
        assertThat(deposits.get(0).getId()).isEqualTo(1);
        assertThat(deposits.get(0).getPlanType()).isEqualTo("basic");
        assertThat(deposits.get(0).getWithdrawals()).hasSize(2);
        assertThat(deposits.get(0).getWithdrawals().get(0).getId()).isEqualTo(5);
        assertThat(deposits.get(0).getWithdrawals().get(0).getAmount()).isEqualByComparingTo("100.00");
        assertThat(deposits.get(0).getWithdrawals().get(1).getId()).isEqualTo(10);
        assertThat(deposits.get(0).getWithdrawals().get(1).getAmount()).isEqualByComparingTo("250.00");
        assertThat(deposits.get(1).getId()).isEqualTo(2);
        assertThat(deposits.get(1).getWithdrawals()).isEmpty();
    }

    @Test
    void findAllForUpdateReturnsDepositsOrderedById() {

        insertDeposit(2, "student", "500.00", LocalDate.of(2026, 9, 1));
        insertDeposit(1, "basic", "1000.00", LocalDate.of(2026, 10, 1));

        List<TimeDepositForUpdateData> deposits = timeDepositRepository.findAllForUpdate();

        assertThat(deposits).hasSize(2);
        assertThat(deposits.get(0).getId()).isEqualTo(1);
        assertThat(deposits.get(0).getPlanType()).isEqualTo("basic");
        assertThat(deposits.get(0).getBalance()).isEqualByComparingTo("1000.00");
        assertThat(deposits.get(0).getOpenedDate()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(deposits.get(1).getId()).isEqualTo(2);
    }

    @Test
    void updateBalancesPersistsBalanceAndInterestDate() {

        insertDeposit(1, "basic", "1000.00", LocalDate.of(2026, 10, 1));

        timeDepositRepository.updateBalances(List.of(
                new TimeDepositBalanceUpdate(1, new BigDecimal("1000.83"), LocalDate.of(2026, 12, 7))));

        TimedepositsRecord stored = dsl.selectFrom(TIMEDEPOSITS)
                .where(TIMEDEPOSITS.ID.eq(1))
                .fetchOne();

        assertThat(stored).isNotNull();
        assertThat(stored.getBalance()).isEqualByComparingTo("1000.83");
        assertThat(stored.getLastinterestapplieddate()).isEqualTo(LocalDate.of(2026, 12, 7));
    }

    private void insertDeposit(int id, String planType, String balance, LocalDate openedDate) {

        dsl.insertInto(TIMEDEPOSITS)
                .set(TIMEDEPOSITS.ID, id)
                .set(TIMEDEPOSITS.PLANTYPE, planType)
                .set(TIMEDEPOSITS.BALANCE, new BigDecimal(balance))
                .set(TIMEDEPOSITS.OPENEDDATE, openedDate)
                .execute();
    }

    private void insertWithdrawal(int id, int timeDepositId, String amount, LocalDate date) {

        dsl.insertInto(WITHDRAWALS)
                .set(WITHDRAWALS.ID, id)
                .set(WITHDRAWALS.TIMEDEPOSITID, timeDepositId)
                .set(WITHDRAWALS.AMOUNT, new BigDecimal(amount))
                .set(WITHDRAWALS.DATE, date)
                .execute();
    }
}
