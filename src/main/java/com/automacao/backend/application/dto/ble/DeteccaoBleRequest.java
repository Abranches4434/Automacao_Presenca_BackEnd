package com.automacao.backend.application.dto.ble;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DeteccaoBleRequest(
    @NotNull UUID identificador,
    @NotNull @Min(-127) @Max(0) Integer rssi
) { }
