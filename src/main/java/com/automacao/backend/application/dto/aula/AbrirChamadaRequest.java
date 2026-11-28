package com.automacao.backend.application.dto.aula;

import jakarta.validation.constraints.Positive;

/** Duração da janela de check-in; omitida = {@code academico.chamada.duracao-padrao-minutos}. */
public record AbrirChamadaRequest(
    @Positive
    Integer duracaoMinutos
) { }
