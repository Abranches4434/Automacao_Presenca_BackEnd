package com.automacao.backend.application.dto.nota;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record NotaUpdateRequest(
    @NotNull
    @DecimalMin("0.00")
    BigDecimal valor
) { }
