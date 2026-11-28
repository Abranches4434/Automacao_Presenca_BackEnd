package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@AllArgsConstructor
@Component
public class ProfessorAccessPolicy {

    private final CurrentUser currentUser;

    public void assertProprioProfessor(UUID professorId) {
        if (currentUser.isAdmin()) {
            return;
        }
        boolean ehProprio = currentUser.professorId().map(id -> id.equals(professorId)).orElse(false);
        if (!ehProprio) {
            throw new ForbiddenOperationException("Acesso negado aos dados de outro professor.");
        }
    }
}
