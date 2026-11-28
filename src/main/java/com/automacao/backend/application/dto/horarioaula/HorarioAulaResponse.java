package com.automacao.backend.application.dto.horarioaula;

import com.automacao.backend.domain.HorarioAula;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

public record HorarioAulaResponse(
    UUID id,
    DayOfWeek diaSemana,
    LocalTime horaInicio,
    LocalTime horaFim,
    int duracaoMinutos,
    String sala,
    boolean status
) {
    public static HorarioAulaResponse fromEntity(HorarioAula h) {
        return new HorarioAulaResponse(
            h.getId(),
            h.getDiaSemana(),
            h.getHoraInicio(),
            h.getHoraFim(),
            h.getDuracaoMinutos(),
            h.getSala(),
            Boolean.TRUE.equals(h.getStatus())
        );
    }
}
