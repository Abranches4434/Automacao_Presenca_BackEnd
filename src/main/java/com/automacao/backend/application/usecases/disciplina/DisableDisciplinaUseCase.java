package com.automacao.backend.application.usecases.disciplina;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class DisableDisciplinaUseCase {
    private final DisciplinaRepository repository;
    private final TurmaRepository turmaRepository;

    @Transactional
    public void execute(UUID id) {
        Disciplina disciplina = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));

        if (!Boolean.TRUE.equals(disciplina.getStatus())) {
            return;
        }

        // RN-DES-05: turmas encerradas/canceladas (histórico) não impedem a desativação
        if (turmaRepository.existsByDisciplinaIdAndSituacaoIn(id, TurmaSituacao.ativas())) {
            throw new BusinessRuleException("Não é possível desativar uma disciplina com turmas abertas ou em andamento.");
        }

        disciplina.setStatus(false);
        repository.save(disciplina);
    }
}
