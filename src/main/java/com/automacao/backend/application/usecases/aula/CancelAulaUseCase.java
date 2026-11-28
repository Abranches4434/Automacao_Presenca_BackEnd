package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaCancelRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.repository.AulaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * RN-AUL-07: cancelar exige motivo; aula cancelada não entra em cálculo de frequência.
 * Máquina de estados: AGENDADA / CHAMADA_ABERTA → CANCELADA. Aula ENCERRADA não pode ser cancelada.
 */
@AllArgsConstructor
@Service
public class CancelAulaUseCase {

    private final AulaRepository aulaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional
    public void execute(UUID id, AulaCancelRequest request) {
        Aula aula = aulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        Turma turma = aula.getTurma();

        turmaAccessPolicy.assertProfessorDaTurma(turma);

        if (aula.isCancelada()) {
            return;
        }
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format(
                "Turma com situação '%s' é somente leitura.", turma.getSituacao()));
        }
        if (aula.getStatus() == AulaStatus.ENCERRADA) {
            throw new BusinessRuleException("Não é possível cancelar uma aula cuja chamada já foi encerrada.");
        }

        aula.cancelar(request.motivo().trim());
        aulaRepository.save(aula);
    }
}
