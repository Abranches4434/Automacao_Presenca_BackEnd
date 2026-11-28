package com.automacao.backend.application.dto.estudante;

import com.automacao.backend.domain.enums.SituacaoAcademica;

import java.util.UUID;

public record EstudanteFilter(
    Boolean status,
    UUID cursoId,
    SituacaoAcademica situacaoAcademica,
    String q
) { }
