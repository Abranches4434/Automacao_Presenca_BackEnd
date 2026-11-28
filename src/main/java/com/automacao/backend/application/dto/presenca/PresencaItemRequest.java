package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.domain.enums.PresencaSituacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record PresencaItemRequest(
    @NotNull
    UUID matriculaId,

    @NotNull
    PresencaSituacao situacao,

    /* obrigatória quando situacao = JUSTIFICADA (RN-PRE-09) */
    @Size(max = 500)
    String justificativa
) { }
