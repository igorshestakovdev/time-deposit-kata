package org.ikigaidigital.dto.service;

import lombok.Value;

import java.time.LocalDate;
import java.util.List;

@Value
public class UpdateBalancesResult {

    LocalDate asOfDate;
    List<UpdatedTimeDeposit> timeDeposits;
}
