package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.repository.PreRequisitoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class RemovePreRequisitoUseCase {

    private final PreRequisitoRepository preRequisitoRepository;

    @Transactional
    public void execute(UUID disciplinaId, UUID preRequisitoId) {
        preRequisitoRepository.delete(preRequisitoRepository.findByDisciplinaIdAndPreRequisitoId(disciplinaId, preRequisitoId)
            .orElseThrow(() -> new NotFoundException("Pré-requisito não encontrado para esta disciplina.")));
    }
}
