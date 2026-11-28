package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Matricula;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Posse da matrícula (§4.4): ADMIN, professor responsável pela turma (🏫) ou o próprio estudante (👤). */
@AllArgsConstructor
@Component
public class MatriculaAccessPolicy {

    private final CurrentUser currentUser;

    public void assertPodeVisualizar(Matricula matricula) {
        if (currentUser.isAdmin()) {
            return;
        }
        UUID professorId = currentUser.professorId().orElse(null);
        if (professorId != null && professorId.equals(matricula.getTurma().getProfessor().getId())) {
            return;
        }
        UUID estudanteId = currentUser.estudanteId().orElse(null);
        if (estudanteId != null && estudanteId.equals(matricula.getEstudante().getId())) {
            return;
        }
        throw new ForbiddenOperationException("Acesso negado à matrícula de outro estudante.");
    }
}
