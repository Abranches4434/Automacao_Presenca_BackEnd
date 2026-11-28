package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** GET /me/matriculas — o estudante vem do token (RN-MAT-14), nunca do request. */
@AllArgsConstructor
@Service
public class GetMinhasMatriculasUseCase {

    private final CurrentUser currentUser;
    private final GetAllMatriculasUseCase getAllMatriculasUseCase;

    public Page<MatriculaResponse> execute(MatriculaFilter filter, Pageable pageable) {
        UUID estudanteId = currentUser.estudanteId()
            .orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de estudante ativo."));
        MatriculaFilter base = filter != null ? filter : new MatriculaFilter(null, null, null, null);
        return getAllMatriculasUseCase.execute(base.comEstudante(estudanteId), pageable);
    }
}
