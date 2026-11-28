package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Turma;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@AllArgsConstructor
@Component
public class TurmaAccessPolicy {

    private final CurrentUser currentUser;

    public void assertProfessorDaTurma(Turma turma) {
        if (currentUser.isAdmin()) {
            return;
        }
        UUID profIdAutenticado = currentUser.professorId().orElse(null);
        if (profIdAutenticado == null || turma.getProfessor() == null || !turma.getProfessor().getId().equals(profIdAutenticado)) {
            throw new ForbiddenOperationException("Operação restrita ao professor responsável pela turma ou administrador.");
        }
    }
}
