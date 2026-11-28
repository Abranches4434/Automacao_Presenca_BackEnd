package com.automacao.backend.application.dto.turma;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record TurmaRequest(
    @NotNull
    UUID disciplinaId,

    @NotNull
    UUID periodoLetivoId,

    @NotNull
    UUID professorId,

    @NotBlank
    @Size(max = 10)
    String codigo,

    @NotNull
    @Positive
    Integer vagas
) { }
