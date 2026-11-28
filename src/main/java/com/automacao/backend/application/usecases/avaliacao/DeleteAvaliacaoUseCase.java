package com.automacao.backend.application.usecases.avaliacao;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.service.RegrasAvaliacaoService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** RN-AVA-05: exclusão física, permitida apenas sem notas lançadas. */
@AllArgsConstructor
@Service
public class DeleteAvaliacaoUseCase {

    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final RegrasAvaliacaoService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional
    public void execute(UUID id) {
        Avaliacao avaliacao = avaliacaoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(avaliacao.getTurma());
        regras.validarTurmaEditavel(avaliacao.getTurma());

        if (notaRepository.existsByAvaliacaoId(id)) {
            throw new BusinessRuleException("Não é possível excluir uma avaliação que já possui notas lançadas.");
        }
        avaliacaoRepository.delete(avaliacao);
    }
}
