package com.automacao.backend.application.dto.periodoletivo;

import com.automacao.backend.domain.enums.PeriodoSituacao;

public record PeriodoLetivoFilter(
    Boolean status,
    PeriodoSituacao situacao,
    Boolean corrente,
    String q
) { }
