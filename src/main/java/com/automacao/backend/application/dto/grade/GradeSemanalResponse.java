package com.automacao.backend.application.dto.grade;

import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Grade semanal (§8). Blocos consecutivos da mesma turma no mesmo dia e sala são agrupados
 * na apresentação (ex.: 18:00–18:40 + 18:40–19:20 → 18:00–19:20); a frequência continua por bloco.
 */
public record GradeSemanalResponse(
    PeriodoLetivoShortResponse periodo,
    List<DiaGrade> dias
) {
    public record DiaGrade(DayOfWeek diaSemana, List<SlotGrade> slots) { }

    public record SlotGrade(
        LocalTime horaInicio,
        LocalTime horaFim,
        String sala,
        UUID turmaId,
        String turmaCodigo,
        String disciplinaCodigo,
        String disciplinaNome,
        String professorNome
    ) { }
}
