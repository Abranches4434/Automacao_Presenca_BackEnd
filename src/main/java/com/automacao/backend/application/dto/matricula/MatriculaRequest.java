package com.automacao.backend.application.dto.matricula;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Matrícula feita pelo ADMIN (D-05: sem autoatendimento do estudante). */
public record MatriculaRequest(
    @NotNull
    UUID estudanteId,

    @NotNull
    UUID turmaId,

    /* D-12: libera disciplina fora da matriz do curso do estudante (RN-MAT-09); omitido = false */
    Boolean extracurricular
) {
    public MatriculaRequest(UUID estudanteId, UUID turmaId) {
        this(estudanteId, turmaId, null);
    }

    public boolean isExtracurricular() {
        return Boolean.TRUE.equals(extracurricular);
    }
}
