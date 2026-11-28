package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.AulaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Registra o conteúdo ministrado na aula. */
@AllArgsConstructor
@Service
public class UpdateAulaUseCase {

    private final AulaRepository aulaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional
    public void execute(UUID id, AulaUpdateRequest request) {
        Aula aula = aulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        Turma turma = aula.getTurma();

        turmaAccessPolicy.assertProfessorDaTurma(turma);

        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format(
                "Turma com situação '%s' é somente leitura.", turma.getSituacao()));
        }
        if (aula.isCancelada()) {
            throw new BusinessRuleException("Não é possível alterar uma aula cancelada.");
        }

        aula.setConteudo(request.conteudo() != null && !request.conteudo().isBlank() ? request.conteudo().trim() : null);
        aulaRepository.save(aula);
    }
}
