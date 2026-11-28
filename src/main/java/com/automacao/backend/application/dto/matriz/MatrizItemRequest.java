package com.automacao.backend.application.dto.matriz;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record MatrizItemRequest(
    @NotNull
    UUID disciplinaId,

    @NotNull
    @Positive
    Integer periodoSugerido,

    /* omitido = obrigatória */
    Boolean obrigatoria
) { }
