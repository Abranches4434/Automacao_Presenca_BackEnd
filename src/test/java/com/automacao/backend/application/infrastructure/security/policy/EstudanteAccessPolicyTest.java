package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstudanteAccessPolicyTest {

    @Mock
    private CurrentUser currentUser;

    @Test
    void devePermitirAdminOuProprioEstudanteEBloquearOutroEstudante() {
        UUID meuId = UUID.randomUUID();
        UUID outroId = UUID.randomUUID();
        var policy = new EstudanteAccessPolicy(currentUser);

        when(currentUser.isAdmin()).thenReturn(true);
        assertDoesNotThrow(() -> policy.assertProprioEstudante(outroId));

        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.estudanteId()).thenReturn(Optional.of(meuId));
        assertDoesNotThrow(() -> policy.assertProprioEstudante(meuId));
        assertThrows(ForbiddenOperationException.class, () -> policy.assertProprioEstudante(outroId));
    }
}
