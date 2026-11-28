package com.automacao.backend.application.usecases.dianaoletivo;

import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.UUID;

@AllArgsConstructor
@Service
public class DeleteDiaNaoLetivoUseCase {

    private final DiaNaoLetivoRepository diaNaoLetivoRepository;
    private final SincronizacaoAulasService sincronizacaoAulasService;

    @Transactional
    public void execute(UUID id) {
        DiaNaoLetivo d = diaNaoLetivoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Dia não letivo não encontrado."));

        UUID periodoId = d.getPeriodoLetivo() != null ? d.getPeriodoLetivo().getId() : null;
        diaNaoLetivoRepository.delete(d);
        diaNaoLetivoRepository.flush();

        // A data volta a ser letiva: recria as aulas futuras que haviam sido removidas
        sincronizacaoAulasService.reconciliarPeriodos(Collections.singleton(periodoId));
    }
}
