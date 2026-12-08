package org.ikigaidigital.dto.repository;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Value
public class StoredTimeDepositData {

    Integer id;
    String planType;
    BigDecimal balance;
    LocalDate openedDate;
    LocalDate lastInterestAppliedDate;
    List<StoredWithdrawalData> withdrawals;
}
