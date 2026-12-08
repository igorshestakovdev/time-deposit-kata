package org.ikigaidigital.repository.impl;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.dto.repository.StoredTimeDepositData;
import org.ikigaidigital.dto.repository.StoredWithdrawalData;
import org.ikigaidigital.dto.repository.TimeDepositBalanceUpdate;
import org.ikigaidigital.dto.repository.TimeDepositForUpdateData;
import org.ikigaidigital.repository.TimeDepositRepository;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.ikigaidigital.repository.impl.jooq.Tables.TIMEDEPOSITS;
import static org.ikigaidigital.repository.impl.jooq.Tables.WITHDRAWALS;

@Repository
@RequiredArgsConstructor
public class TimeDepositRepositoryImpl implements TimeDepositRepository {

    private final DSLContext dsl;

    @Override
    public List<StoredTimeDepositData> findAll() {

        var rows = dsl.select(
                        TIMEDEPOSITS.ID,
                        TIMEDEPOSITS.PLANTYPE,
                        TIMEDEPOSITS.BALANCE,
                        TIMEDEPOSITS.OPENEDDATE,
                        TIMEDEPOSITS.LASTINTERESTAPPLIEDDATE,
                        WITHDRAWALS.ID,
                        WITHDRAWALS.AMOUNT,
                        WITHDRAWALS.DATE)
                .from(TIMEDEPOSITS)
                .leftJoin(WITHDRAWALS).on(WITHDRAWALS.TIMEDEPOSITID.eq(TIMEDEPOSITS.ID))
                .orderBy(TIMEDEPOSITS.ID.asc(), WITHDRAWALS.ID.asc())
                .fetch();

        Map<Integer, StoredTimeDepositData> deposits = new LinkedHashMap<>();

        for (Record row : rows) {

            StoredTimeDepositData deposit = deposits.computeIfAbsent(
                    row.get(TIMEDEPOSITS.ID),
                    id -> toDeposit(row));

            if (row.get(WITHDRAWALS.ID) != null) {

                deposit.getWithdrawals().add(toWithdrawal(row));
            }
        }

        return new ArrayList<>(deposits.values());
    }

    @Override
    public List<TimeDepositForUpdateData> findAllForUpdate() {

        return dsl.select(
                        TIMEDEPOSITS.ID,
                        TIMEDEPOSITS.PLANTYPE,
                        TIMEDEPOSITS.BALANCE,
                        TIMEDEPOSITS.OPENEDDATE,
                        TIMEDEPOSITS.LASTINTERESTAPPLIEDDATE)
                .from(TIMEDEPOSITS)
                .orderBy(TIMEDEPOSITS.ID.asc())
                .forUpdate()
                .fetch(this::toForUpdateData);
    }

    @Override
    public void updateBalances(List<TimeDepositBalanceUpdate> updates) {

        if (updates.isEmpty()) {

            return;
        }

        List<Query> queries = updates.stream()
                .map(this::toUpdateQuery)
                .toList();

        dsl.batch(queries).execute();
    }

    private StoredTimeDepositData toDeposit(Record row) {

        return new StoredTimeDepositData(
                row.get(TIMEDEPOSITS.ID),
                row.get(TIMEDEPOSITS.PLANTYPE),
                row.get(TIMEDEPOSITS.BALANCE),
                row.get(TIMEDEPOSITS.OPENEDDATE),
                row.get(TIMEDEPOSITS.LASTINTERESTAPPLIEDDATE),
                new ArrayList<>());
    }

    private StoredWithdrawalData toWithdrawal(Record row) {

        return new StoredWithdrawalData(
                row.get(WITHDRAWALS.ID),
                row.get(WITHDRAWALS.AMOUNT),
                row.get(WITHDRAWALS.DATE));
    }

    private TimeDepositForUpdateData toForUpdateData(Record row) {

        return new TimeDepositForUpdateData(
                row.get(TIMEDEPOSITS.ID),
                row.get(TIMEDEPOSITS.PLANTYPE),
                row.get(TIMEDEPOSITS.BALANCE),
                row.get(TIMEDEPOSITS.OPENEDDATE),
                row.get(TIMEDEPOSITS.LASTINTERESTAPPLIEDDATE));
    }

    private Query toUpdateQuery(TimeDepositBalanceUpdate update) {

        return dsl.update(TIMEDEPOSITS)
                .set(TIMEDEPOSITS.BALANCE, update.getBalance())
                .set(TIMEDEPOSITS.LASTINTERESTAPPLIEDDATE, update.getLastInterestAppliedDate())
                .where(TIMEDEPOSITS.ID.eq(update.getId()));
    }
}
