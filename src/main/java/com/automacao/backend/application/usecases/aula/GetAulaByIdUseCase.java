package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class GetAulaByIdUseCase {

    /** Situações em que o estudante ainda "pertence" à turma para fins de consulta. */
    private static final List<MatriculaSituacao> VINCULADO = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.TRANCADA,
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public AulaResponse execute(UUID id) {
        Aula aula = aulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));

        if (!currentUser.isAdmin() && !currentUser.isProfessor()) {
            UUID estudanteId = currentUser.estudanteId().orElse(null);
            if (estudanteId == null || !matriculaRepository.existsByEstudanteIdAndTurmaIdAndSituacaoIn(
                estudanteId, aula.getTurma().getId(), VINCULADO)) {
                throw new ForbiddenOperationException("Acesso restrito aos estudantes matriculados na turma.");
            }
        }
        return AulaResponse.fromEntity(aula);
    }
}
