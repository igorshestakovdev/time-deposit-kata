package org.ikigaidigital.api.dto.timedeposit.update;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Result of applying interest to all time deposits")
public class UpdateBalancesResponse {

    @Schema(description = "Date the interest was calculated for", example = "2026-12-07")
    private LocalDate asOfDate;

    @Schema(description = "Time deposits after the update")
    private List<UpdatedTimeDepositResponse> timeDeposits;
}
