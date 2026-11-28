package com.automacao.backend.application.dto.professor;

import com.automacao.backend.domain.enums.Titulacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record ProfessorRequest(
    @NotNull
    UUID usuarioId,

    @NotBlank
    @Size(max = 20)
    String registro,

    @NotBlank
    @Size(max = 100)
    String departamento,

    Titulacao titulacao,

    LocalDate dataContratacao
) { }
