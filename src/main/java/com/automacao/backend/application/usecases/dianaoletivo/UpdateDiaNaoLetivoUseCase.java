package com.automacao.backend.application.usecases.dianaoletivo;

import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoRequest;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateDiaNaoLetivoUseCase {

    private final DiaNaoLetivoRepository diaNaoLetivoRepository;
    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public void execute(UUID id, DiaNaoLetivoRequest request) {
        DiaNaoLetivo d = diaNaoLetivoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Dia não letivo não encontrado."));

        PeriodoLetivo periodo = null;
        if (request.periodoLetivoId() != null) {
            periodo = periodoLetivoRepository.findById(request.periodoLetivoId())
                .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));
        }

        if (periodo != null) {
            if (diaNaoLetivoRepository.existsByDataAndPeriodoLetivoIdAndIdNot(request.data(), periodo.getId(), id)) {
                throw new DataAlreadyRegistered("Já existe outro dia não letivo cadastrado nesta data para este período.");
            }
        } else {
            if (diaNaoLetivoRepository.existsByDataAndPeriodoLetivoIsNullAndIdNot(request.data(), id)) {
                throw new DataAlreadyRegistered("Já existe outro dia não letivo global cadastrado nesta data.");
            }
        }

        UUID periodoAnteriorId = d.getPeriodoLetivo() != null ? d.getPeriodoLetivo().getId() : null;
        boolean calendarioAlterado = !d.getData().equals(request.data())
            || !Objects.equals(periodoAnteriorId, periodo != null ? periodo.getId() : null);

        d.setData(request.data());
        d.setDescricao(request.descricao().trim());
        d.setTipo(request.tipo());
        d.setPeriodoLetivo(periodo);

        diaNaoLetivoRepository.saveAndFlush(d);

        // RN-DNL-01: a data antiga volta a ser letiva e a nova deixa de ser — reconcilia os dois lados
        if (calendarioAlterado) {
            sincronizacaoAulasService.reconciliarPeriodos(
                Arrays.asList(periodoAnteriorId, periodo != null ? periodo.getId() : null)
            );
        }
    }
}
