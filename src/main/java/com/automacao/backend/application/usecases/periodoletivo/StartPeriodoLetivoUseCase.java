package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class StartPeriodoLetivoUseCase {

    private final PeriodoLetivoRepository repository;

    @Transactional
    public void execute(UUID id) {
        PeriodoLetivo periodo = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));

        if (periodo.getSituacao() != PeriodoSituacao.PLANEJADO) {
            throw new BusinessRuleException(String.format("Apenas períodos no estado PLANEJADO podem ser iniciados. Estado atual: %s", periodo.getSituacao()));
        }

        periodo.setSituacao(PeriodoSituacao.EM_ANDAMENTO);
        repository.save(periodo);
    }
}
