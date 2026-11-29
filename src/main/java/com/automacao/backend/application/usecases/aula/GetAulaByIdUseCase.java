package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.aula.AulaResponse.MinhaPresenca;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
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
    private final PresencaRepository presencaRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public AulaResponse execute(UUID id) {
        Aula aula = aulaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));

        MinhaPresenca minhaPresenca = null;
        if (!currentUser.isAdmin() && !currentUser.isProfessor()) {
            UUID estudanteId = currentUser.estudanteId().orElse(null);
            Optional<Matricula> matricula = estudanteId == null ? Optional.empty()
                : matriculaRepository.findFirstByEstudanteIdAndTurmaIdAndSituacaoIn(
                    estudanteId, aula.getTurma().getId(), VINCULADO);
            if (matricula.isEmpty()) {
                throw new ForbiddenOperationException("Acesso restrito aos estudantes matriculados na turma.");
            }
            minhaPresenca = presencaRepository.findByAulaIdAndMatriculaId(id, matricula.get().getId())
                .map(MinhaPresenca::from)
                .orElse(null);
        }
        return AulaResponse.fromEntity(aula, minhaPresenca);
    }
}
