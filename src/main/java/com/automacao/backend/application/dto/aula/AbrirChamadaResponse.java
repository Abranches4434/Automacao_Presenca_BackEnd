package com.automacao.backend.application.dto.aula;

import java.time.LocalDateTime;
import java.util.UUID;

/** Retornado apenas ao professor responsável / ADMIN (RN-PRE-05). */
public record AbrirChamadaResponse(
    UUID aulaId,
    String codigo,
    LocalDateTime expiraEm
) { }
