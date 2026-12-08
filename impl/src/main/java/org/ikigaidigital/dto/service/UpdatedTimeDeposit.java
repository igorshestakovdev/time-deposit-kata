package org.ikigaidigital.dto.service;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
public class UpdatedTimeDeposit {

    Integer id;
    String planType;
    BigDecimal balance;
    LocalDate lastInterestAppliedDate;
}
