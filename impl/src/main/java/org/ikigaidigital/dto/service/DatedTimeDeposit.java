package org.ikigaidigital.dto.service;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@EqualsAndHashCode
@ToString
@AllArgsConstructor
public class DatedTimeDeposit {

    private final int id;
    private final String planType;
    @Setter
    private BigDecimal balance;
    private final LocalDate openedDate;
    @Setter
    private LocalDate lastInterestAppliedDate;
}
