package org.ikigaidigital.dto.repository;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
public class StoredWithdrawalData {

    Integer id;
    BigDecimal amount;
    LocalDate date;
}
