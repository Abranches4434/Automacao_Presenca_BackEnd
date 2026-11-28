package com.automacao.backend.application.dto.periodoletivo;

import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.PeriodoSituacao;

import java.time.LocalDate;
import java.util.UUID;

public record PeriodoLetivoShortResponse(
    UUID id,
    String nome,
    LocalDate dataInicio,
    LocalDate dataFim,
    PeriodoSituacao situacao,
    boolean status
) {
    public static PeriodoLetivoShortResponse fromEntity(PeriodoLetivo periodo) {
        return new PeriodoLetivoShortResponse(
            periodo.getId(),
            periodo.getNome(),
            periodo.getDataInicio(),
            periodo.getDataFim(),
            periodo.getSituacao(),
            Boolean.TRUE.equals(periodo.getStatus())
        );
    }
}
