package org.ikigaidigital.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.ikigaidigital.api.dto.common.ApiErrorResponse;
import org.ikigaidigital.api.dto.timedeposit.retrieve.GetTimeDepositsResponse;
import org.ikigaidigital.api.dto.timedeposit.update.UpdateBalancesResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Tag(name = "Time Deposits", description = "Retrieval of time deposits and monthly interest application")
@RequestMapping("/api/time-deposits")
public interface TimeDepositApi {

    @Operation(
            summary = "Retrieve all time deposits",
            description = "Returns every time deposit with its balance, dates and withdrawals."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Time deposits returned"),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Insufficient role",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping
    GetTimeDepositsResponse getTimeDeposits();

    @Operation(
            summary = "Update the balances of all time deposits",
            description = "Applies one month of interest to every eligible time deposit as of the given date."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Balances updated"),
            @ApiResponse(responseCode = "400", description = "Invalid date parameter",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Insufficient role",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/update-balances")
    UpdateBalancesResponse updateBalances(
            @Parameter(description = "As-of date in ISO-8601 format. Defaults to today.", example = "2026-12-07")
            @RequestParam(name = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date);
}
