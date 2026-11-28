package com.automacao.backend.application.dto.nota;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record NotaItemRequest(
    @NotNull
    UUID matriculaId,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal valor
) { }
