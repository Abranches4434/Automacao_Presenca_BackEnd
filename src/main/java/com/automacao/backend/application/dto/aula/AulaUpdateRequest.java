package com.automacao.backend.application.dto.aula;

import jakarta.validation.constraints.Size;

/** Registro do conteúdo ministrado na aula. */
public record AulaUpdateRequest(
    @Size(max = 1000)
    String conteudo
) { }
