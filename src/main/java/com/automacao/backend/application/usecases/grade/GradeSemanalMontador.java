package com.automacao.backend.application.usecases.grade;

import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse.DiaGrade;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse.SlotGrade;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Monta a grade semanal a partir dos horários (sem entidade própria — §5.14).
 * Blocos consecutivos da mesma turma, no mesmo dia e sala, viram um único slot (18:00–18:40 + 18:40–19:20 → 18:00–19:20).
 */
public final class GradeSemanalMontador {

    private GradeSemanalMontador() { }

    public static GradeSemanalResponse montar(PeriodoLetivo periodo, List<HorarioAula> horarios) {
        Map<DayOfWeek, List<SlotGrade>> porDia = new TreeMap<>();

        List<HorarioAula> ordenados = horarios.stream()
            .sorted(Comparator.comparing(HorarioAula::getDiaSemana).thenComparing(HorarioAula::getHoraInicio))
            .toList();

        for (HorarioAula h : ordenados) {
            List<SlotGrade> slots = porDia.computeIfAbsent(h.getDiaSemana(), d -> new ArrayList<>());
            Turma turma = h.getTurma();
            SlotGrade ultimo = slots.isEmpty() ? null : slots.get(slots.size() - 1);

            if (ultimo != null
                && ultimo.turmaId().equals(turma.getId())
                && ultimo.horaFim().equals(h.getHoraInicio())
                && Objects.equals(ultimo.sala(), h.getSala())) {
                slots.set(slots.size() - 1, new SlotGrade(
                    ultimo.horaInicio(), h.getHoraFim(), ultimo.sala(), ultimo.turmaId(), ultimo.turmaCodigo(),
                    ultimo.disciplinaCodigo(), ultimo.disciplinaNome(), ultimo.professorNome()));
                continue;
            }

            slots.add(new SlotGrade(
                h.getHoraInicio(),
                h.getHoraFim(),
                h.getSala(),
                turma.getId(),
                turma.getCodigo(),
                turma.getDisciplina().getCodigo(),
                turma.getDisciplina().getNome(),
                turma.getProfessor() != null && turma.getProfessor().getUsuario() != null
                    ? turma.getProfessor().getUsuario().getNome() : null
            ));
        }

        List<DiaGrade> dias = porDia.entrySet().stream()
            .map(e -> new DiaGrade(e.getKey(), List.copyOf(e.getValue())))
            .toList();
        return new GradeSemanalResponse(PeriodoLetivoShortResponse.fromEntity(periodo), dias);
    }
}
