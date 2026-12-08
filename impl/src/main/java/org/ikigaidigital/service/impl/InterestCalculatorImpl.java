package org.ikigaidigital.service.impl;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.dto.service.DatedTimeDeposit;
import org.ikigaidigital.service.InterestCalculator;
import org.ikigaidigital.utils.TimeDeposit;
import org.ikigaidigital.utils.TimeDepositCalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class InterestCalculatorImpl implements InterestCalculator {

    private final TimeDepositCalculator timeDepositCalculator;

    @Override
    public void updateBalance(List<DatedTimeDeposit> timeDeposits, LocalDate asOfDate) {

        if (timeDeposits.isEmpty()) {

            return;
        }

        List<TimeDeposit> legacyDeposits = new ArrayList<>(timeDeposits.size());

        for (DatedTimeDeposit deposit : timeDeposits) {

            legacyDeposits.add(
                    new TimeDeposit(
                            deposit.getId(),
                            deposit.getPlanType(),
                            deposit.getBalance().doubleValue(),
                            deposit.getOpenedDate(),
                            deposit.getLastInterestAppliedDate()
                    )
            );
        }

        timeDepositCalculator.updateBalance(legacyDeposits, asOfDate);

        for (int i = 0; i < timeDeposits.size(); i++) {

            DatedTimeDeposit target = timeDeposits.get(i);
            TimeDeposit updated = legacyDeposits.get(i);

            target.setBalance(toMoney(updated.getBalance()));
            target.setLastInterestAppliedDate(updated.getLastInterestAppliedDate());
        }
    }

    private BigDecimal toMoney(Double value) {

        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
