package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.domain.enums.PresencaSituacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Ajuste/justificativa de uma presença existente (RN-PRE-09). */
public record PresencaUpdateRequest(
    @NotNull
    PresencaSituacao situacao,

    @Size(max = 500)
    String justificativa
) { }
