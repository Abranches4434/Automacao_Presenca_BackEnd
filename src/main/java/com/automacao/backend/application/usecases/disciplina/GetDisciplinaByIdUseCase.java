package com.automacao.backend.application.usecases.disciplina;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetDisciplinaByIdUseCase {
    private final DisciplinaRepository repository;

    public DisciplinaShortResponse execute(UUID id) {
        Disciplina disciplina = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));
        return DisciplinaShortResponse.fromEntity(disciplina);
    }
}
