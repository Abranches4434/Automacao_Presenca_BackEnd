package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

@AllArgsConstructor
@Service
public class ConflitoHorarioService {

    private final HorarioAulaRepository horarioAulaRepository;

    public void validarConflitos(
        UUID turmaId,
        UUID professorId,
        UUID periodoId,
        DayOfWeek diaSemana,
        LocalTime inicio,
        LocalTime fim,
        String sala,
        UUID ignoreHorarioId
    ) {
        // RN-HOR-01: horaFim > horaInicio
        if (!fim.isAfter(inicio)) {
            throw new BusinessRuleException("A hora de fim deve ser estritamente posterior à hora de início.");
        }

        // RN-HOR-02: sobreposição de horários na mesma turma
        if (horarioAulaRepository.existsSobreposicaoNaTurma(turmaId, diaSemana, inicio, fim, ignoreHorarioId)) {
            throw new BusinessRuleException("Horário sobrepõe outro horário existente nesta mesma turma.");
        }

        // RN-HOR-03: conflito de professor no mesmo período
        validarConflitoProfessor(turmaId, professorId, periodoId, diaSemana, inicio, fim, ignoreHorarioId);

        // RN-HOR-04: conflito de sala (comparação sem diferenciar maiúsculas/minúsculas)
        if (sala != null && !sala.isBlank()) {
            if (horarioAulaRepository.existsConflitoSala(
                sala.trim(), periodoId, TurmaSituacao.ativas(), diaSemana, inicio, fim, ignoreHorarioId
            )) {
                throw new BusinessRuleException(String.format("A sala '%s' já está ocupada por outra turma neste mesmo dia e horário.", sala.trim()));
            }
        }
    }

    /**
     * RN-HOR-03: o professor não pode ter dois horários sobrepostos no mesmo dia, em turmas ativas do mesmo período.
     * Horários da própria turma ({@code turmaId}) são ignorados.
     */
    public void validarConflitoProfessor(
        UUID turmaId,
        UUID professorId,
        UUID periodoId,
        DayOfWeek diaSemana,
        LocalTime inicio,
        LocalTime fim,
        UUID ignoreHorarioId
    ) {
        if (horarioAulaRepository.existsConflitoProfessor(
            professorId, periodoId, TurmaSituacao.ativas(), diaSemana, inicio, fim, turmaId, ignoreHorarioId
        )) {
            throw new BusinessRuleException("O professor já possui aula alocada em outra turma com horário conflitante neste mesmo dia e período.");
        }
    }
}
