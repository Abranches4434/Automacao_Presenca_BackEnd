package com.automacao.backend.application.dto.turma;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.dto.horarioaula.HorarioAulaResponse;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.TurmaSituacao;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record TurmaResponse(
    UUID id,
    String codigo,
    Integer vagas,
    long vagasOcupadas,
    TurmaSituacao situacao,
    DisciplinaShortResponse disciplina,
    PeriodoLetivoShortResponse periodoLetivo,
    ProfessorShortResponse professor,
    List<HorarioAulaResponse> horarios
) {
    public static TurmaResponse fromEntity(Turma turma, long vagasOcupadas) {
        return new TurmaResponse(
            turma.getId(),
            turma.getCodigo(),
            turma.getVagas(),
            vagasOcupadas,
            turma.getSituacao(),
            turma.getDisciplina() != null ? DisciplinaShortResponse.fromEntity(turma.getDisciplina()) : null,
            turma.getPeriodoLetivo() != null ? PeriodoLetivoShortResponse.fromEntity(turma.getPeriodoLetivo()) : null,
            turma.getProfessor() != null ? ProfessorShortResponse.fromEntity(turma.getProfessor()) : null,
            horariosAtivos(turma)
        );
    }

    /** Apenas horários ativos, ordenados por dia da semana e hora de início (mesmo critério de GET /turmas/{id}/horarios). */
    private static List<HorarioAulaResponse> horariosAtivos(Turma turma) {
        if (turma.getHorarios() == null) {
            return List.of();
        }
        return turma.getHorarios().stream()
            .filter(h -> Boolean.TRUE.equals(h.getStatus()))
            .sorted(Comparator.comparing(HorarioAula::getDiaSemana).thenComparing(HorarioAula::getHoraInicio))
            .map(HorarioAulaResponse::fromEntity)
            .toList();
    }
}
