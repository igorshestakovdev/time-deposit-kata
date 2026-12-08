package org.ikigaidigital.dto.service;

import lombok.Value;

import java.util.List;

@Value
public class GetTimeDepositsResult {

    List<TimeDepositDetails> timeDeposits;
}
