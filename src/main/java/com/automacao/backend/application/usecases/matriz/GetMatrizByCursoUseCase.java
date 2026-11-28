package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.dto.matriz.MatrizItemResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class GetMatrizByCursoUseCase {

    private final CursoRepository cursoRepository;
    private final MatrizCurricularRepository matrizRepository;

    @Transactional(readOnly = true)
    public List<MatrizItemResponse> execute(UUID cursoId) {
        if (!cursoRepository.existsById(cursoId)) {
            throw new NotFoundException("Curso não encontrado.");
        }
        return matrizRepository.findByCursoIdOrderByPeriodoSugeridoAscDisciplinaCodigoAsc(cursoId).stream()
            .map(MatrizItemResponse::fromEntity)
            .toList();
    }
}
