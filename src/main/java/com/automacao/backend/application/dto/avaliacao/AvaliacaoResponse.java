package com.automacao.backend.application.dto.avaliacao;

import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.enums.TipoAvaliacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AvaliacaoResponse(
    UUID id,
    UUID turmaId,
    String nome,
    TipoAvaliacao tipo,
    BigDecimal peso,
    BigDecimal notaMaxima,
    LocalDate data,
    String descricao,
    long notasLancadas,
    long totalMatriculas
) {
    public static AvaliacaoResponse fromEntity(Avaliacao a, long notasLancadas, long totalMatriculas) {
        return new AvaliacaoResponse(a.getId(), a.getTurma().getId(), a.getNome(), a.getTipo(), a.getPeso(),
            a.getNotaMaxima(), a.getData(), a.getDescricao(), notasLancadas, totalMatriculas);
    }
}
