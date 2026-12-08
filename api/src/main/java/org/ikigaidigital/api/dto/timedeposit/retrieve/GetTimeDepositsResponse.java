package org.ikigaidigital.api.dto.timedeposit.retrieve;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "All time deposits")
public class GetTimeDepositsResponse {

    @Schema(description = "Time deposits ordered by identifier")
    private List<TimeDepositResponse> timeDeposits;
}
