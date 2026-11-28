package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.service.ChamadaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

/**
 * RN-PRE-06: encerra a chamada e registra falta automática para quem não tem presença.
 * Também aceita aula AGENDADA já ocorrida — é a "chamada manual" (professor lança e encerra sem check-in).
 */
@AllArgsConstructor
@Service
public class CloseChamadaUseCase {

    private final AulaRepository aulaRepository;
    private final ChamadaService chamadaService;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final Clock clock;

    @Transactional
    public void execute(UUID aulaId) {
        Aula aula = aulaRepository.findByIdForUpdate(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        if (aula.getStatus() == AulaStatus.ENCERRADA) {
            return;
        }
        if (aula.isCancelada()) {
            throw new BusinessRuleException("Aula cancelada não tem chamada.");
        }
        if (aula.getTurma().getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("A chamada só pode ser encerrada em turma EM_ANDAMENTO.");
        }
        if (aula.getData().isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException("Não é possível encerrar a chamada de uma aula futura.");
        }

        chamadaService.encerrar(aula);
    }
}
