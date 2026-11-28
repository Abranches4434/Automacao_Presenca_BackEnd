package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.dto.matriz.MatrizItemUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.MatrizCurricular;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateMatrizItemUseCase {

    private final MatrizCurricularRepository matrizRepository;

    @Transactional
    public void execute(UUID id, MatrizItemUpdateRequest request) {
        MatrizCurricular item = matrizRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Item da matriz não encontrado."));
        AddMatrizItemUseCase.validarPeriodo(request.periodoSugerido(), item.getCurso());
        item.setPeriodoSugerido(request.periodoSugerido());
        item.setObrigatoria(request.obrigatoria());
        matrizRepository.save(item);
    }
}
