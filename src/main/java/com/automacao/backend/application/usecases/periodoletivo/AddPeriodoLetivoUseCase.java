package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoRequest;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddPeriodoLetivoUseCase {
    private final PeriodoLetivoRepository repository;

    @Transactional
    public PeriodoLetivoShortResponse execute(PeriodoLetivoRequest request) {
        String nome = request.nome().trim();

        if (!request.dataFim().isAfter(request.dataInicio())) {
            throw new InvalidDataException("A data de fim deve ser posterior à data de início.");
        }
        if (repository.existsByNome(nome)) {
            throw new DataAlreadyRegistered("Já existe um período letivo cadastrado com esse nome.");
        }

        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setNome(nome);
        periodo.setDataInicio(request.dataInicio());
        periodo.setDataFim(request.dataFim());
        periodo.setSituacao(PeriodoSituacao.PLANEJADO);

        repository.save(periodo);
        return PeriodoLetivoShortResponse.fromEntity(periodo);
    }
}
