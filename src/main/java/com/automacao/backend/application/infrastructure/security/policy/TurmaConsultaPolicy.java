package com.automacao.backend.application.infrastructure.security.policy;

import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.MatriculaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Leitura de dados internos da turma (avaliações, por exemplo — §4.4): ADMIN, professor responsável (🏫) ou
 * estudante com matrícula não cancelada na turma (👤). Escrita continua em {@link TurmaAccessPolicy}.
 */
@AllArgsConstructor
@Component
public class TurmaConsultaPolicy {

    private static final List<MatriculaSituacao> VINCULADO = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.TRANCADA,
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final CurrentUser currentUser;
    private final MatriculaRepository matriculaRepository;

    public void assertPodeConsultar(Turma turma) {
        if (currentUser.isAdmin()) {
            return;
        }
        UUID professorId = currentUser.professorId().orElse(null);
        if (professorId != null && professorId.equals(turma.getProfessor().getId())) {
            return;
        }
        UUID estudanteId = currentUser.estudanteId().orElse(null);
        if (estudanteId != null && matriculaRepository.existsByEstudanteIdAndTurmaIdAndSituacaoIn(estudanteId, turma.getId(), VINCULADO)) {
            return;
        }
        throw new ForbiddenOperationException("Acesso restrito ao professor da turma, administradores e estudantes matriculados.");
    }
}
