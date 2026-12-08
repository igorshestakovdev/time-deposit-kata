package org.ikigaidigital.api.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Uniform error payload")
public class ApiErrorResponse {

    @Schema(description = "Stable machine-readable error code", example = "INVALID_REQUEST")
    private String code;

    @Schema(description = "Human-readable explanation", example = "Invalid value for parameter 'date'")
    private String detail;

    @Schema(description = "Request correlation identifier", example = "3f1c2a9e-8f7d-4b2a-9c1e-2d3f4a5b6c7d")
    private String requestId;

    @Schema(description = "Moment the error was produced")
    private OffsetDateTime timestamp;

    public static ApiErrorResponse of(ApiErrorCode code, String detail, String requestId) {

        return new ApiErrorResponse(code.name(), detail, requestId, OffsetDateTime.now(ZoneOffset.UTC));
    }
}
