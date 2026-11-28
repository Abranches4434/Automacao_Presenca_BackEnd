package com.automacao.backend.application.dto.estudante;

import com.automacao.backend.domain.Estudante;

import java.util.UUID;

/** Visão resumida do estudante para listas (sem CPF — §4.5). */
public record EstudanteResumoResponse(
    UUID id,
    String nome,
    String registroAcademico
) {
    public static EstudanteResumoResponse fromEntity(Estudante estudante) {
        return new EstudanteResumoResponse(
            estudante.getId(),
            estudante.getUsuario() != null ? estudante.getUsuario().getNome() : null,
            estudante.getRegistroAcademico()
        );
    }
}
