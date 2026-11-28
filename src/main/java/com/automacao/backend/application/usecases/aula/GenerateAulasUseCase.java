package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.GeracaoAulasResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * RN-AUL-01…04: gera as aulas datadas da turma para todo o período letivo a partir dos horários ativos.
 * Idempotente — reexecutar só cria o que falta e reconcilia as aulas futuras.
 */
@AllArgsConstructor
@Service
public class GenerateAulasUseCase {

    private final TurmaRepository turmaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public GeracaoAulasResponse execute(UUID turmaId) {
        // Lock pessimista: evita duas gerações concorrentes da mesma turma
        Turma turma = turmaRepository.findByIdForUpdate(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        validate(turma);

        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        return GeracaoAulasResponse.fromResultado(
            sincronizacaoAulasService.sincronizar(turma, periodo.getDataInicio())
        );
    }

    private void validate(Turma turma) {
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format(
                "Aulas só podem ser geradas para turmas ABERTAS ou EM_ANDAMENTO. Situação atual: %s", turma.getSituacao()));
        }
        if (turma.getPeriodoLetivo().getSituacao() == PeriodoSituacao.ENCERRADO) {
            throw new BusinessRuleException("Não é possível gerar aulas em um período letivo encerrado.");
        }
        if (horarioAulaRepository.countByTurmaIdAndStatusTrue(turma.getId()) == 0) {
            throw new BusinessRuleException("A turma não possui horários de aula ativos para gerar aulas.");
        }
    }
}
