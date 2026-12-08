package org.ikigaidigital.dto.service;

import lombok.Value;

import java.time.LocalDate;

@Value
public class UpdateBalancesCommand {

    LocalDate asOfDate;
}
