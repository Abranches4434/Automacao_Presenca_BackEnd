package com.automacao.backend.application.dto.dianaoletivo;

import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.enums.TipoDiaNaoLetivo;

import java.time.LocalDate;
import java.util.UUID;

public record DiaNaoLetivoResponse(
    UUID id,
    LocalDate data,
    String descricao,
    TipoDiaNaoLetivo tipo,
    UUID periodoLetivoId,
    String periodoLetivoNome
) {
    public static DiaNaoLetivoResponse fromEntity(DiaNaoLetivo d) {
        return new DiaNaoLetivoResponse(
            d.getId(),
            d.getData(),
            d.getDescricao(),
            d.getTipo(),
            d.getPeriodoLetivo() != null ? d.getPeriodoLetivo().getId() : null,
            d.getPeriodoLetivo() != null ? d.getPeriodoLetivo().getNome() : null
        );
    }
}
