package com.automacao.backend.application.usecases.curso;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class DisableCursoUseCase {
    private final CursoRepository repository;
    private final EstudanteRepository estudanteRepository;

    @Transactional
    public void execute(UUID id) {
        Curso curso = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Curso não encontrado."));

        if (!Boolean.TRUE.equals(curso.getStatus())) {
            return;
        }
        if (estudanteRepository.existsByCursoIdAndStatusTrue(id)) {
            throw new BusinessRuleException("Não é possível desativar um curso que possui estudantes ativos.");
        }

        curso.setStatus(false);
        repository.save(curso);
    }
}
