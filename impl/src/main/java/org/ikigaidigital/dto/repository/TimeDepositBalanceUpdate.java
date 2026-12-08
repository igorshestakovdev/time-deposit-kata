package org.ikigaidigital.dto.repository;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
public class TimeDepositBalanceUpdate {

    Integer id;
    BigDecimal balance;
    LocalDate lastInterestAppliedDate;
}
