package com.automacao.backend.application.dto.matricula;

import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.util.UUID;

public record MatriculaFilter(
    UUID estudanteId,
    UUID turmaId,
    UUID periodoLetivoId,
    MatriculaSituacao situacao
) {
    public MatriculaFilter comTurma(UUID turmaId) {
        return new MatriculaFilter(estudanteId, turmaId, periodoLetivoId, situacao);
    }

    public MatriculaFilter comEstudante(UUID estudanteId) {
        return new MatriculaFilter(estudanteId, turmaId, periodoLetivoId, situacao);
    }
}
