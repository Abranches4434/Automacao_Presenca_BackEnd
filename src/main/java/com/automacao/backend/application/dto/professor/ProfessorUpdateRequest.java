package com.automacao.backend.application.dto.professor;

import com.automacao.backend.domain.enums.Titulacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProfessorUpdateRequest(
    @NotBlank
    @Size(max = 20)
    String registro,

    @NotBlank
    @Size(max = 100)
    String departamento,

    Titulacao titulacao,

    LocalDate dataContratacao
) { }
