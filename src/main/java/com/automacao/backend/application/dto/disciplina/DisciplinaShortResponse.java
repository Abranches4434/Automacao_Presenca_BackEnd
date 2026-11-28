package com.automacao.backend.application.dto.disciplina;

import com.automacao.backend.domain.Disciplina;

import java.util.UUID;

public record DisciplinaShortResponse(
    UUID id,
    String codigo,
    String nome,
    String ementa,
    Integer cargaHoraria,
    boolean status
) {
    public static DisciplinaShortResponse fromEntity(Disciplina disciplina) {
        return new DisciplinaShortResponse(
            disciplina.getId(),
            disciplina.getCodigo(),
            disciplina.getNome(),
            disciplina.getEmenta(),
            disciplina.getCargaHoraria(),
            Boolean.TRUE.equals(disciplina.getStatus())
        );
    }
}
