package com.automacao.backend.application.dto.estudante;

import com.automacao.backend.application.dto.curso.CursoShortResponse;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.enums.SituacaoAcademica;

import java.time.LocalDate;
import java.util.UUID;

public record EstudanteShortResponse(
    UUID id,
    UUID usuarioId,
    String nome,
    String registroAcademico,
    LocalDate dataIngresso,
    SituacaoAcademica situacaoAcademica,
    CursoShortResponse curso,
    boolean status
) {
    public static EstudanteShortResponse fromEntity(Estudante estudante) {
        return new EstudanteShortResponse(
            estudante.getId(),
            estudante.getUsuario() != null ? estudante.getUsuario().getId() : null,
            estudante.getUsuario() != null ? estudante.getUsuario().getNome() : null,
            estudante.getRegistroAcademico(),
            estudante.getDataIngresso(),
            estudante.getSituacaoAcademica(),
            estudante.getCurso() != null ? CursoShortResponse.fromEntity(estudante.getCurso()) : null,
            Boolean.TRUE.equals(estudante.getStatus())
        );
    }
}
