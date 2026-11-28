package com.automacao.backend.application.dto.estudante;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record EstudanteUpdateRequest(
    @NotNull
    UUID cursoId,

    @NotNull
    LocalDate dataIngresso
) { }
