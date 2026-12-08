package org.ikigaidigital.dto.repository;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
public class TimeDepositForUpdateData {

    Integer id;
    String planType;
    BigDecimal balance;
    LocalDate openedDate;
    LocalDate lastInterestAppliedDate;
}
