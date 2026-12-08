package org.ikigaidigital.service;

import org.ikigaidigital.dto.service.GetTimeDepositsResult;
import org.ikigaidigital.dto.service.UpdateBalancesCommand;
import org.ikigaidigital.dto.service.UpdateBalancesResult;

public interface TimeDepositService {

    GetTimeDepositsResult getTimeDeposits();

    UpdateBalancesResult updateBalances(UpdateBalancesCommand command);
}
