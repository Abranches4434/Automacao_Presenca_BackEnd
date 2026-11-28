package com.automacao.backend.application.dto.nota;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Lançamento em lote (upsert por matrícula) — RN-NOT-04. */
public record NotaLoteRequest(
    @NotEmpty
    @Size(max = 300)
    List<@Valid NotaItemRequest> itens
) { }
