package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class ClosePeriodoLetivoUseCase {

    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final TurmaRepository turmaRepository;

    @Transactional
    public void execute(UUID id) {
        PeriodoLetivo periodo = periodoLetivoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));

        if (periodo.getSituacao() != PeriodoSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("Apenas períodos em andamento podem ser encerrados.");
        }

        // RN-PER-03: encerrar exige todas as turmas encerradas ou canceladas
        boolean possuiTurmasAbertas = turmaRepository.existsByPeriodoLetivoIdAndSituacaoIn(
            id, List.of(TurmaSituacao.ABERTA, TurmaSituacao.EM_ANDAMENTO)
        );
        if (possuiTurmasAbertas) {
            throw new BusinessRuleException("Não é possível encerrar o período: existem turmas abertas ou em andamento vinculadas.");
        }

        periodo.setSituacao(PeriodoSituacao.ENCERRADO);
        periodoLetivoRepository.save(periodo);
    }
}
