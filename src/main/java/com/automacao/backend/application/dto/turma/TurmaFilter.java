package com.automacao.backend.application.dto.turma;

import com.automacao.backend.domain.enums.TurmaSituacao;

import java.util.UUID;

/**
 * @param cursoId apenas turmas de disciplinas que constam na matriz do curso (§8 — turmas disponíveis para matrícula)
 */
public record TurmaFilter(
    UUID periodoLetivoId,
    UUID disciplinaId,
    UUID professorId,
    TurmaSituacao situacao,
    String q,
    UUID cursoId
) {
    public TurmaFilter(UUID periodoLetivoId, UUID disciplinaId, UUID professorId, TurmaSituacao situacao, String q) {
        this(periodoLetivoId, disciplinaId, professorId, situacao, q, null);
    }
}
