package com.automacao.backend.application.dto.aula;

import java.time.LocalDateTime;

/** Retornado ao professor responsável/ADMIN sem expor o código em AulaResponse (RN-PRE-05). */
public record ChamadaResponse(String codigo, LocalDateTime expiraEm) { }
