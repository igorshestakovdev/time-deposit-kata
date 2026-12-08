package org.ikigaidigital.service.impl;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ikigaidigital.dto.repository.StoredTimeDepositData;
import org.ikigaidigital.dto.repository.StoredWithdrawalData;
import org.ikigaidigital.dto.repository.TimeDepositBalanceUpdate;
import org.ikigaidigital.dto.repository.TimeDepositForUpdateData;
import org.ikigaidigital.dto.service.DatedTimeDeposit;
import org.ikigaidigital.dto.service.GetTimeDepositsResult;
import org.ikigaidigital.dto.service.TimeDepositDetails;
import org.ikigaidigital.dto.service.UpdateBalancesCommand;
import org.ikigaidigital.dto.service.UpdateBalancesResult;
import org.ikigaidigital.dto.service.UpdatedTimeDeposit;
import org.ikigaidigital.dto.service.WithdrawalDetails;
import org.ikigaidigital.repository.TimeDepositRepository;
import org.ikigaidigital.service.InterestCalculator;
import org.ikigaidigital.service.TimeDepositService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class TimeDepositServiceImpl implements TimeDepositService {

    private static final String BALANCES_UPDATED_METRIC = "time.deposit.balances.updated";
    private static final String OTHER_PLAN_TYPE = "other";

    private final TimeDepositRepository timeDepositRepository;
    private final InterestCalculator interestCalculator;
    private final Clock clock;
    private final MeterRegistry meterRegistry;

    @Override
    @Transactional(readOnly = true)
    public GetTimeDepositsResult getTimeDeposits() {

        List<TimeDepositDetails> timeDeposits = timeDepositRepository.findAll().stream()
                .map(this::toDetails)
                .toList();

        return new GetTimeDepositsResult(timeDeposits);
    }

    @Override
    @Transactional
    public UpdateBalancesResult updateBalances(UpdateBalancesCommand command) {

        LocalDate asOfDate = resolveAsOfDate(command);

        List<TimeDepositForUpdateData> storedDeposits = timeDepositRepository.findAllForUpdate();

        Map<Integer, TimeDepositForUpdateData> storedById = storedDeposits.stream()
                .collect(Collectors.toMap(TimeDepositForUpdateData::getId, Function.identity()));

        List<DatedTimeDeposit> timeDeposits = storedDeposits.stream()
                .map(this::toDomain)
                .toList();

        interestCalculator.updateBalance(timeDeposits, asOfDate);

        List<TimeDepositBalanceUpdate> updates = timeDeposits.stream()
                .map(this::toBalanceUpdate)
                .toList();

        timeDepositRepository.updateBalances(updates);

        recordAppliedInterest(updates, storedById);

        List<UpdatedTimeDeposit> updatedTimeDeposits = timeDeposits.stream()
                .map(this::toUpdatedTimeDeposit)
                .toList();

        log.info("Updated balances for {} time deposits as of {}", updatedTimeDeposits.size(), asOfDate);

        return new UpdateBalancesResult(asOfDate, updatedTimeDeposits);
    }

    private LocalDate resolveAsOfDate(UpdateBalancesCommand command) {

        if (command == null || command.getAsOfDate() == null) {

            return LocalDate.now(clock);
        }

        return command.getAsOfDate();
    }

    private void recordAppliedInterest(List<TimeDepositBalanceUpdate> updates,
                                       Map<Integer, TimeDepositForUpdateData> storedById) {

        for (TimeDepositBalanceUpdate update : updates) {

            TimeDepositForUpdateData stored = storedById.get(update.getId());

            if (update.getBalance().compareTo(stored.getBalance()) != 0) {

                meterRegistry.counter(BALANCES_UPDATED_METRIC, "planType", planTypeLabel(stored.getPlanType()))
                        .increment();
            }
        }
    }

    private String planTypeLabel(String planType) {

        if (planType == null) {

            return OTHER_PLAN_TYPE;
        }

        return switch (planType) {

            case "basic", "student", "premium" -> planType;
            default -> OTHER_PLAN_TYPE;
        };
    }

    private TimeDepositDetails toDetails(StoredTimeDepositData stored) {

        List<WithdrawalDetails> withdrawals = stored.getWithdrawals().stream()
                .map(this::toWithdrawalDetails)
                .toList();

        return new TimeDepositDetails(stored.getId(), stored.getPlanType(), stored.getBalance(),
                stored.getOpenedDate(), stored.getLastInterestAppliedDate(), withdrawals);
    }

    private WithdrawalDetails toWithdrawalDetails(StoredWithdrawalData stored) {

        return new WithdrawalDetails(stored.getId(), stored.getAmount(), stored.getDate());
    }

    private DatedTimeDeposit toDomain(TimeDepositForUpdateData stored) {

        return new DatedTimeDeposit(stored.getId(), stored.getPlanType(), stored.getBalance(),
                stored.getOpenedDate(), stored.getLastInterestAppliedDate());
    }

    private TimeDepositBalanceUpdate toBalanceUpdate(DatedTimeDeposit timeDeposit) {

        return new TimeDepositBalanceUpdate(timeDeposit.getId(), timeDeposit.getBalance(),
                timeDeposit.getLastInterestAppliedDate());
    }

    private UpdatedTimeDeposit toUpdatedTimeDeposit(DatedTimeDeposit timeDeposit) {

        return new UpdatedTimeDeposit(timeDeposit.getId(), timeDeposit.getPlanType(),
                timeDeposit.getBalance(), timeDeposit.getLastInterestAppliedDate());
    }
}
