package com.automacao.backend.application.dto.estudante;

import com.automacao.backend.domain.enums.SituacaoAcademica;
import jakarta.validation.constraints.NotNull;

public record SituacaoEstudanteRequest(
    @NotNull
    SituacaoAcademica situacaoAcademica
) { }
