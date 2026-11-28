package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

/** Resolve o período informado ou, se omitido, o período corrente (RN-PER-06). */
@AllArgsConstructor
@Service
public class PeriodoCorrenteService {

    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final Clock clock;

    public PeriodoLetivo resolver(UUID periodoLetivoId) {
        if (periodoLetivoId != null) {
            return periodoLetivoRepository.findById(periodoLetivoId)
                .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));
        }
        return periodoLetivoRepository.findCorrentes(LocalDate.now(clock)).stream()
            .findFirst()
            .orElseThrow(() -> new NotFoundException("Nenhum período letivo corrente; informe periodoLetivoId."));
    }
}
