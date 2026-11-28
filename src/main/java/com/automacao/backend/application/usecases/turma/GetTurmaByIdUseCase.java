package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.turma.TurmaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.TurmaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetTurmaByIdUseCase {

    private final TurmaRepository turmaRepository;

    @Transactional(readOnly = true)
    public TurmaResponse execute(UUID id) {
        Turma turma = turmaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        return TurmaResponse.fromEntity(turma, 0);
    }
}
