package com.automacao.backend.application.dto.horarioaula;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record HorarioAulaRequest(
    @NotNull
    DayOfWeek diaSemana,

    @NotNull
    LocalTime horaInicio,

    @NotNull
    LocalTime horaFim,

    @Size(max = 50)
    String sala
) { }
