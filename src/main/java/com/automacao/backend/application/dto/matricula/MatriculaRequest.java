package com.automacao.backend.application.dto.matricula;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Matrícula feita pelo ADMIN (D-05: sem autoatendimento do estudante). */
public record MatriculaRequest(
    @NotNull
    UUID estudanteId,

    @NotNull
    UUID turmaId
) { }
