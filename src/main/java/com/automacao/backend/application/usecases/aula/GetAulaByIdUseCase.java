package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.repository.AulaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetAulaByIdUseCase {

    private final AulaRepository aulaRepository;

    @Transactional(readOnly = true)
    public AulaResponse execute(UUID id) {
        return aulaRepository.findById(id)
            .map(AulaResponse::fromEntity)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
    }
}
