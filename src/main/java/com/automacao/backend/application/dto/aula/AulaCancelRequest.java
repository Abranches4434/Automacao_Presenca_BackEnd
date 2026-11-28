package com.automacao.backend.application.dto.aula;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AulaCancelRequest(
    @NotBlank
    @Size(max = 300)
    String motivo
) { }
