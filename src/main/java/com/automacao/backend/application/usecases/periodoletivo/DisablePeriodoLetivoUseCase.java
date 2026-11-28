package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class DisablePeriodoLetivoUseCase {
    private final PeriodoLetivoRepository repository;
    private final TurmaRepository turmaRepository;

    @Transactional
    public void execute(UUID id) {
        PeriodoLetivo periodo = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));

        if (!Boolean.TRUE.equals(periodo.getStatus())) {
            return;
        }

        // RN-DES-06: não desativar período com turmas ABERTA/EM_ANDAMENTO
        if (turmaRepository.existsByPeriodoLetivoIdAndSituacaoIn(id, TurmaSituacao.ativas())) {
            throw new BusinessRuleException("Não é possível desativar um período letivo com turmas abertas ou em andamento.");
        }

        periodo.setStatus(false);
        repository.save(periodo);
    }
}
