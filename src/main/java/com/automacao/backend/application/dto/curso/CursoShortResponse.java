package com.automacao.backend.application.dto.curso;

import com.automacao.backend.domain.Curso;

import java.util.UUID;

public record CursoShortResponse(
    UUID id,
    String codigo,
    String nome,
    String descricao,
    Integer duracaoSemestres,
    boolean status
) {
    public static CursoShortResponse fromEntity(Curso curso) {
        return new CursoShortResponse(
            curso.getId(),
            curso.getCodigo(),
            curso.getNome(),
            curso.getDescricao(),
            curso.getDuracaoSemestres(),
            Boolean.TRUE.equals(curso.getStatus())
        );
    }
}
