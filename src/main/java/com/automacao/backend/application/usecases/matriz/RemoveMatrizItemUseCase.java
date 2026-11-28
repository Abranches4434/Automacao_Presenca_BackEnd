package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.MatrizCurricular;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Exclusão física: a matriz é parâmetro de currículo; matrículas já feitas não são afetadas. */
@AllArgsConstructor
@Service
public class RemoveMatrizItemUseCase {

    private final MatrizCurricularRepository matrizRepository;

    @Transactional
    public void execute(UUID id) {
        MatrizCurricular item = matrizRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Item da matriz não encontrado."));
        matrizRepository.delete(item);
    }
}
