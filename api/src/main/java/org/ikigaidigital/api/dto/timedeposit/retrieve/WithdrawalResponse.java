package org.ikigaidigital.api.dto.timedeposit.retrieve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Withdrawal registered for a time deposit")
public class WithdrawalResponse {

    @Schema(description = "Withdrawal identifier", example = "1")
    private Integer id;

    @Schema(description = "Withdrawn amount", example = "100.00")
    private BigDecimal amount;

    @Schema(description = "Withdrawal date", example = "2026-11-15")
    private LocalDate date;
}
