package org.ikigaidigital.dto.service;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
public class WithdrawalDetails {

    Integer id;
    BigDecimal amount;
    LocalDate date;
}
