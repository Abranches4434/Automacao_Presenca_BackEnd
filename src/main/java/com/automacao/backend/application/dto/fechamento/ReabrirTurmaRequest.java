package com.automacao.backend.application.dto.fechamento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReabrirTurmaRequest(
    @NotBlank
    @Size(max = 300)
    String motivo
) { }
