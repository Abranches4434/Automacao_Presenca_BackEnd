package com.automacao.backend.application.usecases.grade;

import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * GET /me/grade-semanal. Usuário com os dois perfis recebe a grade de estudante, a menos que peça
 * {@code perfil=PROFESSOR}. O id vem sempre do token, nunca do request (§4.4).
 */
@AllArgsConstructor
@Service
public class GetMinhaGradeSemanalUseCase {

    public enum Perfil { ESTUDANTE, PROFESSOR }

    private final CurrentUser currentUser;
    private final GetGradeSemanalEstudanteUseCase gradeEstudante;
    private final GetGradeSemanalProfessorUseCase gradeProfessor;

    public GradeSemanalResponse execute(UUID periodoLetivoId, Perfil perfil) {
        Optional<UUID> estudanteId = currentUser.estudanteId();
        Optional<UUID> professorId = currentUser.professorId();

        if (perfil == Perfil.PROFESSOR || (perfil == null && estudanteId.isEmpty())) {
            return professorId
                .map(id -> gradeProfessor.execute(id, periodoLetivoId))
                .orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de professor ativo."));
        }
        return estudanteId
            .map(id -> gradeEstudante.execute(id, periodoLetivoId))
            .orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de estudante ativo."));
    }
}
