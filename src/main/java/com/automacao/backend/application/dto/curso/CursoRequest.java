package com.automacao.backend.application.dto.curso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CursoRequest(
    @NotBlank
    @Size(max = 20)
    String codigo,

    @NotBlank
    @Size(max = 100)
    String nome,

    @NotBlank
    @Size(max = 200)
    String descricao,

    @NotNull
    @Positive
    Integer duracaoSemestres
) { }
