package com.automacao.backend.application.dto.usuario;

import com.automacao.backend.application.infrastructure.validation.SenhaForte;
import jakarta.validation.constraints.NotBlank;

public record UsuarioSenhaRequest(
    @NotBlank
    @SenhaForte
    String novaSenha,

    @NotBlank
    String senhaAntiga
) { }
