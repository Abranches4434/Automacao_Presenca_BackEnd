package com.automacao.backend.application.dto.presenca;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Lançamento manual em lote (upsert por matrícula) — RN-PRE-07. */
public record PresencaLoteRequest(
    @NotEmpty
    @Size(max = 300)
    List<@Valid PresencaItemRequest> itens
) { }
