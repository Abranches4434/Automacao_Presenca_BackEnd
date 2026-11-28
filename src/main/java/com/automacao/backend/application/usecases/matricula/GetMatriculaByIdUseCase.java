package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.MatriculaAccessPolicy;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.repository.MatriculaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetMatriculaByIdUseCase {

    private final MatriculaRepository matriculaRepository;
    private final MatriculaAccessPolicy matriculaAccessPolicy;

    @Transactional(readOnly = true)
    public MatriculaResponse execute(UUID id) {
        Matricula matricula = matriculaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));
        matriculaAccessPolicy.assertPodeVisualizar(matricula);
        return MatriculaResponse.fromEntity(matricula);
    }
}
