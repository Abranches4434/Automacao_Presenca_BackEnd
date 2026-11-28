package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;

import java.time.LocalDateTime;
import java.util.UUID;

public record PresencaResponse(
    UUID id,
    UUID aulaId,
    UUID matriculaId,
    EstudanteResumoResponse estudante,
    PresencaSituacao situacao,
    PresencaOrigem origem,
    LocalDateTime registradaEm,
    String justificativa
) {
    public static PresencaResponse fromEntity(Presenca p) {
        return new PresencaResponse(
            p.getId(),
            p.getAula().getId(),
            p.getMatricula().getId(),
            EstudanteResumoResponse.fromEntity(p.getMatricula().getEstudante()),
            p.getSituacao(),
            p.getOrigem(),
            p.getRegistradaEm(),
            p.getJustificativa()
        );
    }
}
