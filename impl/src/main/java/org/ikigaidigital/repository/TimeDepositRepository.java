package org.ikigaidigital.repository;

import org.ikigaidigital.dto.repository.StoredTimeDepositData;
import org.ikigaidigital.dto.repository.TimeDepositBalanceUpdate;
import org.ikigaidigital.dto.repository.TimeDepositForUpdateData;

import java.util.List;

public interface TimeDepositRepository {

    List<StoredTimeDepositData> findAll();

    List<TimeDepositForUpdateData> findAllForUpdate();

    void updateBalances(List<TimeDepositBalanceUpdate> updates);
}
