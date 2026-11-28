package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@AllArgsConstructor
@Component
public class EstudanteAccessPolicy {

    private final CurrentUser currentUser;

    public void assertProprioEstudante(UUID estudanteId) {
        if (currentUser.isAdmin()) {
            return;
        }
        boolean ehProprio = currentUser.estudanteId()
            .map(id -> id.equals(estudanteId))
            .orElse(false);
        if (!ehProprio) {
            throw new ForbiddenOperationException("Acesso negado ao registro de outro estudante.");
        }
    }
}
