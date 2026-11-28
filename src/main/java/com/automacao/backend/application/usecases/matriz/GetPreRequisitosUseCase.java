package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.PreRequisitoRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class GetPreRequisitosUseCase {

    private final DisciplinaRepository disciplinaRepository;
    private final PreRequisitoRepository preRequisitoRepository;

    @Transactional(readOnly = true)
    public List<DisciplinaShortResponse> execute(UUID disciplinaId) {
        if (!disciplinaRepository.existsById(disciplinaId)) {
            throw new NotFoundException("Disciplina não encontrada.");
        }
        return preRequisitoRepository.findByDisciplinaId(disciplinaId).stream()
            .map(p -> DisciplinaShortResponse.fromEntity(p.getPreRequisito()))
            .sorted(Comparator.comparing(DisciplinaShortResponse::codigo))
            .toList();
    }
}
