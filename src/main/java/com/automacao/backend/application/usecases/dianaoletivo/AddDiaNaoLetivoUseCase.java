package com.automacao.backend.application.usecases.dianaoletivo;

import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoRequest;
import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoResponse;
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

import java.util.Collections;

@AllArgsConstructor
@Service
public class AddDiaNaoLetivoUseCase {

    private final DiaNaoLetivoRepository diaNaoLetivoRepository;
    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public DiaNaoLetivoResponse execute(DiaNaoLetivoRequest request) {
        PeriodoLetivo periodo = null;
        if (request.periodoLetivoId() != null) {
            periodo = periodoLetivoRepository.findById(request.periodoLetivoId())
                .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));
        }

        if (periodo != null) {
            if (diaNaoLetivoRepository.existsByDataAndPeriodoLetivoId(request.data(), periodo.getId())) {
                throw new DataAlreadyRegistered("Já existe um dia não letivo cadastrado nesta data para este período.");
            }
        } else {
            if (diaNaoLetivoRepository.existsByDataAndPeriodoLetivoIsNull(request.data())) {
                throw new DataAlreadyRegistered("Já existe um dia não letivo global cadastrado nesta data.");
            }
        }

        DiaNaoLetivo d = new DiaNaoLetivo();
        d.setData(request.data());
        d.setDescricao(request.descricao().trim());
        d.setTipo(request.tipo());
        d.setPeriodoLetivo(periodo);

        diaNaoLetivoRepository.saveAndFlush(d);

        // RN-DNL-01: aulas futuras AGENDADA nessa data deixam de existir (null = dia global, afeta todos os períodos)
        sincronizacaoAulasService.reconciliarPeriodos(Collections.singleton(periodo != null ? periodo.getId() : null));

        return DiaNaoLetivoResponse.fromEntity(d);
    }
}
