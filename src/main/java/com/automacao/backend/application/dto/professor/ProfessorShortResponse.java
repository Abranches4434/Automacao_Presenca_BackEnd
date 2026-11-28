package com.automacao.backend.application.dto.professor;

import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.enums.Titulacao;

import java.time.LocalDate;
import java.util.UUID;

public record ProfessorShortResponse(
    UUID id,
    UUID usuarioId,
    String nome,
    String registro,
    String departamento,
    Titulacao titulacao,
    LocalDate dataContratacao,
    boolean status
) {
    public static ProfessorShortResponse fromEntity(Professor professor) {
        return new ProfessorShortResponse(
            professor.getId(),
            professor.getUsuario() != null ? professor.getUsuario().getId() : null,
            professor.getUsuario() != null ? professor.getUsuario().getNome() : null,
            professor.getRegistro(),
            professor.getDepartamento(),
            professor.getTitulacao(),
            professor.getDataContratacao(),
            Boolean.TRUE.equals(professor.getStatus())
        );
    }
}
