package org.ikigaidigital.api.dto.timedeposit.update;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Time deposit after balance update")
public class UpdatedTimeDepositResponse {

    @Schema(description = "Time deposit identifier", example = "1")
    private Integer id;

    @Schema(description = "Plan type", example = "basic")
    private String planType;

    @Schema(description = "Balance after interest application", example = "10008.33")
    private BigDecimal balance;

    @Schema(description = "Date interest was last applied", example = "2026-12-07", nullable = true)
    private LocalDate lastInterestAppliedDate;
}
