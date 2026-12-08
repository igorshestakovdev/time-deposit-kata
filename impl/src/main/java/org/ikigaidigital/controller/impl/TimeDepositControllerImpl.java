package org.ikigaidigital.controller.impl;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.api.controller.TimeDepositApi;
import org.ikigaidigital.api.dto.timedeposit.retrieve.GetTimeDepositsResponse;
import org.ikigaidigital.api.dto.timedeposit.retrieve.TimeDepositResponse;
import org.ikigaidigital.api.dto.timedeposit.retrieve.WithdrawalResponse;
import org.ikigaidigital.api.dto.timedeposit.update.UpdateBalancesResponse;
import org.ikigaidigital.api.dto.timedeposit.update.UpdatedTimeDepositResponse;
import org.ikigaidigital.dto.service.GetTimeDepositsResult;
import org.ikigaidigital.dto.service.TimeDepositDetails;
import org.ikigaidigital.dto.service.UpdateBalancesCommand;
import org.ikigaidigital.dto.service.UpdateBalancesResult;
import org.ikigaidigital.dto.service.UpdatedTimeDeposit;
import org.ikigaidigital.dto.service.WithdrawalDetails;
import org.ikigaidigital.service.TimeDepositService;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class TimeDepositControllerImpl implements TimeDepositApi {

    private final TimeDepositService timeDepositService;

    @Override
    public GetTimeDepositsResponse getTimeDeposits() {

        GetTimeDepositsResult result = timeDepositService.getTimeDeposits();
        List<TimeDepositResponse> timeDeposits = result.getTimeDeposits().stream()
                .map(this::toTimeDepositResponse)
                .toList();

        return new GetTimeDepositsResponse(timeDeposits);
    }

    @Override
    public UpdateBalancesResponse updateBalances(LocalDate date) {

        UpdateBalancesResult result = timeDepositService.updateBalances(new UpdateBalancesCommand(date));

        List<UpdatedTimeDepositResponse> timeDeposits = result.getTimeDeposits().stream()
                .map(this::toUpdatedTimeDepositResponse)
                .toList();

        return new UpdateBalancesResponse(result.getAsOfDate(), timeDeposits);
    }

    private TimeDepositResponse toTimeDepositResponse(TimeDepositDetails details) {

        List<WithdrawalResponse> withdrawals = details.getWithdrawals().stream()
                .map(this::toWithdrawalResponse)
                .toList();

        return new TimeDepositResponse(details.getId(), details.getPlanType(), details.getBalance(),
                details.getOpenedDate(), details.getLastInterestAppliedDate(), withdrawals);
    }

    private WithdrawalResponse toWithdrawalResponse(WithdrawalDetails details) {

        return new WithdrawalResponse(details.getId(), details.getAmount(), details.getDate());
    }

    private UpdatedTimeDepositResponse toUpdatedTimeDepositResponse(UpdatedTimeDeposit updated) {

        return new UpdatedTimeDepositResponse(updated.getId(), updated.getPlanType(), updated.getBalance(),
                updated.getLastInterestAppliedDate());
    }
}
