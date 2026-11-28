package com.automacao.backend.application.usecases.horarioaula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * RN-HOR-05: horário nunca é apagado — é desativado. As aulas futuras AGENDADA dele são removidas/canceladas
 * pela reconciliação; aulas passadas ou com chamada são preservadas.
 */
@AllArgsConstructor
@Service
public class DisableHorarioAulaUseCase {

    private final HorarioAulaRepository horarioAulaRepository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public void execute(UUID id) {
        HorarioAula horario = horarioAulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Horário de aula não encontrado."));

        if (!Boolean.TRUE.equals(horario.getStatus())) {
            return;
        }

        Turma turma = horario.getTurma();
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException("Horários só podem ser removidos em turmas ABERTAS ou EM_ANDAMENTO.");
        }

        horario.setStatus(false);
        horarioAulaRepository.save(horario);

        sincronizacaoAulasService.reconciliarSeHouverAulas(turma);
    }
}
