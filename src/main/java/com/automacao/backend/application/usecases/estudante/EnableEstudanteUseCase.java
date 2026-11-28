package com.automacao.backend.application.usecases.estudante;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.repository.EstudanteRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class EnableEstudanteUseCase {
    private final EstudanteRepository repository;

    @Transactional
    public void execute(UUID id) {
        Estudante estudante = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));

        if (Boolean.TRUE.equals(estudante.getStatus())) {
            return;
        }
        if (!Boolean.TRUE.equals(estudante.getUsuario().getStatus())) {
            throw new BusinessRuleException("Não é possível reativar estudante cujo usuário está desativado.");
        }
        if (!Boolean.TRUE.equals(estudante.getCurso().getStatus())) {
            throw new BusinessRuleException("Não é possível reativar estudante cujo curso está desativado.");
        }

        estudante.setStatus(true);
        repository.save(estudante);
    }
}
