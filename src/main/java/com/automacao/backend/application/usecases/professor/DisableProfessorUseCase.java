package com.automacao.backend.application.usecases.professor;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class DisableProfessorUseCase {
    private final ProfessorRepository repository;
    private final TurmaRepository turmaRepository;

    @Transactional
    public void execute(UUID id) {
        Professor professor = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Professor não encontrado."));

        if (!Boolean.TRUE.equals(professor.getStatus())) {
            return;
        }

        // RN-DES-03: não desativar professor responsável por turma ABERTA/EM_ANDAMENTO
        if (turmaRepository.existsByProfessorIdAndSituacaoIn(id, TurmaSituacao.ativas())) {
            throw new BusinessRuleException("Não é possível desativar um professor responsável por turmas abertas ou em andamento.");
        }

        professor.setStatus(false);
        repository.save(professor);
    }
}
