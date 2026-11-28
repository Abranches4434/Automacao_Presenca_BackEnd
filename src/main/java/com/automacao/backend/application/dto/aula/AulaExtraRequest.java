package com.automacao.backend.application.dto.aula;

import com.automacao.backend.domain.enums.AulaTipo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Aula de reposição ou extra, criada manualmente e sem vínculo com horário (RN-AUL-05). */
public record AulaExtraRequest(
    @NotNull
    UUID turmaId,

    /* REPOSICAO ou EXTRA */
    @NotNull
    AulaTipo tipo,

    @NotNull
    LocalDate data,

    @NotNull
    LocalTime horaInicio,

    @NotNull
    LocalTime horaFim,

    @Size(max = 50)
    String sala,

    @Size(max = 1000)
    String conteudo
) { }
