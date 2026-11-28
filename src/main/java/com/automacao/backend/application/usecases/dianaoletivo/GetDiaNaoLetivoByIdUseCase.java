package com.automacao.backend.application.usecases.dianaoletivo;

import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetDiaNaoLetivoByIdUseCase {

    private final DiaNaoLetivoRepository diaNaoLetivoRepository;

    public DiaNaoLetivoResponse execute(UUID id) {
        DiaNaoLetivo d = diaNaoLetivoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Dia não letivo não encontrado."));
        return DiaNaoLetivoResponse.fromEntity(d);
    }
}
