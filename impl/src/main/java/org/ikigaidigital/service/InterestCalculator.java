package org.ikigaidigital.service;

import org.ikigaidigital.dto.service.DatedTimeDeposit;

import java.time.LocalDate;
import java.util.List;

public interface InterestCalculator {

    void updateBalance(List<DatedTimeDeposit> timeDeposits, LocalDate asOfDate);
}
