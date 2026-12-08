package org.ikigaidigital.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class TimeDepositCalculator {
    public void updateBalance(List<TimeDeposit> xs, LocalDate asOfDate) {
        for (int i = 0; i < xs.size(); i++) {
            double interest = 0;
            long age = ChronoUnit.DAYS.between(xs.get(i).getOpenedDate(), asOfDate);

            if (age > 30) {
                if (xs.get(i).getPlanType().equals("student")) {
                    if (age < 366) {
                        interest += xs.get(i).getBalance() * 0.03 / 12;
                    }
                } else if (xs.get(i).getPlanType().equals("premium")) {
                    if (age > 45) {
                        interest += xs.get(i).getBalance() * 0.05 / 12;
                    }
                } else if (xs.get(i).getPlanType().equals("basic")) {
                    interest += xs.get(i).getBalance() * 0.01 / 12;
                }
            }

            double a2d = xs.get(i).getBalance() + (new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP)).doubleValue();
            xs.get(i).setBalance(a2d);
            if (interest > 0) {
                xs.get(i).setLastInterestAppliedDate(asOfDate);
            }
        }
    }
}
