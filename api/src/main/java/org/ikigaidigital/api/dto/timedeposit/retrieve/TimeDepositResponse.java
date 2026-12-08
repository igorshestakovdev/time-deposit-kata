package org.ikigaidigital.api.dto.timedeposit.retrieve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Time deposit with its withdrawals")
public class TimeDepositResponse {

    @Schema(description = "Time deposit identifier", example = "1")
    private Integer id;

    @Schema(description = "Plan type", example = "basic")
    private String planType;

    @Schema(description = "Current balance", example = "10008.33")
    private BigDecimal balance;

    @Schema(description = "Date the deposit was opened", example = "2026-10-01")
    private LocalDate openedDate;

    @Schema(description = "Date interest was last applied", example = "2026-12-07", nullable = true)
    private LocalDate lastInterestAppliedDate;

    @Schema(description = "Withdrawals of the deposit")
    private List<WithdrawalResponse> withdrawals;
}
