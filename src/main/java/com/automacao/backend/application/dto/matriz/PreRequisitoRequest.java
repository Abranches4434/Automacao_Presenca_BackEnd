package com.automacao.backend.application.dto.matriz;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PreRequisitoRequest(
    @NotNull
    UUID preRequisitoId
) { }
