package com.automacao.backend.application.usecases.professor;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.repository.ProfessorRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class EnableProfessorUseCase {
    private final ProfessorRepository repository;

    @Transactional
    public void execute(UUID id) {
        Professor professor = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Professor não encontrado."));

        if (Boolean.TRUE.equals(professor.getStatus())) {
            return;
        }
        if (!Boolean.TRUE.equals(professor.getUsuario().getStatus())) {
            throw new BusinessRuleException("Não é possível reativar professor cujo usuário está desativado.");
        }

        professor.setStatus(true);
        repository.save(professor);
    }
}
