package com.automacao.backend.application.dto.nota;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.Nota;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record NotaResponse(
    UUID id,
    UUID matriculaId,
    UUID avaliacaoId,
    EstudanteResumoResponse estudante,
    BigDecimal valor,
    LocalDateTime lancadaEm,
    String lancadaPor
) {
    public static NotaResponse fromEntity(Nota n) {
        return new NotaResponse(
            n.getId(),
            n.getMatricula().getId(),
            n.getAvaliacao().getId(),
            EstudanteResumoResponse.fromEntity(n.getMatricula().getEstudante()),
            n.getValor(),
            n.getLancadaEm(),
            n.getLancadaPor() != null ? n.getLancadaPor().getNome() : null
        );
    }
}
