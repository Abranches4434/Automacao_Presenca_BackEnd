package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdatePeriodoLetivoUseCase {
    private final PeriodoLetivoRepository repository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public void execute(UUID id, PeriodoLetivoRequest request) {
        PeriodoLetivo periodo = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));

        boolean datasAlteradas = !periodo.getDataInicio().equals(request.dataInicio())
            || !periodo.getDataFim().equals(request.dataFim());

        if (periodo.getSituacao() == PeriodoSituacao.ENCERRADO && datasAlteradas) {
            throw new BusinessRuleException("Não é possível alterar as datas de um período letivo encerrado.");
        }
        if (!request.dataFim().isAfter(request.dataInicio())) {
            throw new InvalidDataException("A data de fim deve ser posterior à data de início.");
        }

        String nome = request.nome().trim();
        if (repository.existsByNomeAndIdNot(nome, id)) {
            throw new DataAlreadyRegistered("Já existe outro período letivo cadastrado com esse nome.");
        }

        periodo.setNome(nome);
        periodo.setDataInicio(request.dataInicio());
        periodo.setDataFim(request.dataFim());
        repository.saveAndFlush(periodo);

        // RN-PER-04 / RN-AUL-06: datas alteradas → reconcilia as aulas futuras das turmas do período
        if (datasAlteradas) {
            sincronizacaoAulasService.reconciliarTurmasDoPeriodo(id);
        }
    }
}
