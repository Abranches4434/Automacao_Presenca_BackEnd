package com.automacao.backend.application.dto.turma;

import com.automacao.backend.domain.enums.TurmaSituacao;

import java.util.UUID;

public record TurmaFilter(
    UUID periodoLetivoId,
    UUID disciplinaId,
    UUID professorId,
    TurmaSituacao situacao,
    String q
) { }
