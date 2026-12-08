package org.ikigaidigital.dto.service;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Value
public class TimeDepositDetails {

    Integer id;
    String planType;
    BigDecimal balance;
    LocalDate openedDate;
    LocalDate lastInterestAppliedDate;
    List<WithdrawalDetails> withdrawals;
}
