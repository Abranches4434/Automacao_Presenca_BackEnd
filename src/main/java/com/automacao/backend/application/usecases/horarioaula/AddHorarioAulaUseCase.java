package com.automacao.backend.application.usecases.horarioaula;

import com.automacao.backend.application.dto.horarioaula.HorarioAulaRequest;
import com.automacao.backend.application.dto.horarioaula.HorarioAulaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ConflitoHorarioService;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class AddHorarioAulaUseCase {

    private final TurmaRepository turmaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final ConflitoHorarioService conflitoHorarioService;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public HorarioAulaResponse execute(UUID turmaId, HorarioAulaRequest request) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        if (turma.getSituacao() != TurmaSituacao.ABERTA && turma.getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("Horários só podem ser adicionados a turmas ABERTAS ou EM_ANDAMENTO.");
        }

        conflitoHorarioService.validarConflitos(
            turmaId,
            turma.getProfessor().getId(),
            turma.getPeriodoLetivo().getId(),
            request.diaSemana(),
            request.horaInicio(),
            request.horaFim(),
            request.sala(),
            null
        );

        HorarioAula horario = new HorarioAula();
        horario.setTurma(turma);
        horario.setDiaSemana(request.diaSemana());
        horario.setHoraInicio(request.horaInicio());
        horario.setHoraFim(request.horaFim());
        horario.setSala(request.sala() != null ? request.sala().trim() : null);
        horario.setStatus(true);

        horarioAulaRepository.save(horario);

        // RN-AUL-06: se a turma já tem aulas geradas, cria as aulas futuras do novo horário
        sincronizacaoAulasService.reconciliarSeHouverAulas(turma);
        return HorarioAulaResponse.fromEntity(horario);
    }
}
