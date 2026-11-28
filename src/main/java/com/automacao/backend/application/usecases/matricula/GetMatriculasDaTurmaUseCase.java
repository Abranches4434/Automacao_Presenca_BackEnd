package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.TurmaRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** GET /turmas/{id}/matriculas — ADMIN ou professor responsável (🏫). */
@AllArgsConstructor
@Service
public class GetMatriculasDaTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final GetAllMatriculasUseCase getAllMatriculasUseCase;

    @Transactional(readOnly = true)
    public Page<MatriculaResponse> execute(UUID turmaId, MatriculaFilter filter, Pageable pageable) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);

        MatriculaFilter base = filter != null ? filter : new MatriculaFilter(null, null, null, null);
        return getAllMatriculasUseCase.execute(base.comTurma(turmaId), pageable);
    }
}
