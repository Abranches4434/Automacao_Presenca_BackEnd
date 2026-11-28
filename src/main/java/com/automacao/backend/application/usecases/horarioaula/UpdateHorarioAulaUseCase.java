package com.automacao.backend.application.usecases.horarioaula;

import com.automacao.backend.application.dto.horarioaula.HorarioAulaRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.service.ConflitoHorarioService;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateHorarioAulaUseCase {

    private final HorarioAulaRepository horarioAulaRepository;
    private final ConflitoHorarioService conflitoHorarioService;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public void execute(UUID id, HorarioAulaRequest request) {
        HorarioAula horario = horarioAulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Horário de aula não encontrado."));

        Turma turma = horario.getTurma();
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException("Horários só podem ser alterados em turmas ABERTAS ou EM_ANDAMENTO.");
        }
        if (!Boolean.TRUE.equals(horario.getStatus())) {
            throw new BusinessRuleException("Não é possível alterar um horário desativado; cadastre um novo horário.");
        }

        conflitoHorarioService.validarConflitos(
            turma.getId(),
            turma.getProfessor().getId(),
            turma.getPeriodoLetivo().getId(),
            request.diaSemana(),
            request.horaInicio(),
            request.horaFim(),
            request.sala(),
            id
        );

        horario.setDiaSemana(request.diaSemana());
        horario.setHoraInicio(request.horaInicio());
        horario.setHoraFim(request.horaFim());
        horario.setSala(request.sala() != null && !request.sala().isBlank() ? request.sala().trim() : null);
        horarioAulaRepository.save(horario);

        // RN-AUL-06: reconcilia apenas as aulas futuras AGENDADA (histórico preservado)
        sincronizacaoAulasService.reconciliarSeHouverAulas(turma);
    }
}
