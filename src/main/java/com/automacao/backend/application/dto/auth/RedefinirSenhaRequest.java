package com.automacao.backend.application.dto.auth;

import com.automacao.backend.application.infrastructure.validation.SenhaForte;
import jakarta.validation.constraints.NotBlank;

public record RedefinirSenhaRequest(
    @NotBlank
    String token,

    @NotBlank
    @SenhaForte
    String novaSenha
) { }
