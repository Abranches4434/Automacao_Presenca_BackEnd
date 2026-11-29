package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.aula.AulaResponse.MinhaPresenca;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.usecases.grade.GetMinhaGradeSemanalUseCase.Perfil;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * GET /me/aulas?data= (§8 — aulas do dia): aulas do usuário logado na data (padrão: hoje), com status — o app usa
 * {@code status = CHAMADA_ABERTA} para mostrar o botão de check-in. O código da chamada nunca é exposto.
 */
@AllArgsConstructor
@Service
public class GetMinhasAulasUseCase {

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AulaResponse> execute(LocalDate data, Perfil perfil) {
        LocalDate dia = data != null ? data : LocalDate.now(clock);
        Optional<UUID> estudanteId = currentUser.estudanteId();
        Optional<UUID> professorId = currentUser.professorId();

        Specification<Aula> doUsuario;
        if (perfil == Perfil.PROFESSOR || (perfil == null && estudanteId.isEmpty())) {
            UUID id = professorId.orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de professor ativo."));
            doUsuario = (root, query, cb) -> cb.equal(root.get("turma").get("professor").get("id"), id);
        } else {
            UUID id = estudanteId.orElseThrow(() -> new BusinessRuleException("O usuário não possui perfil de estudante ativo."));
            doUsuario = turmasDoEstudante(id);
        }

        Specification<Aula> doDia = (root, query, cb) -> cb.equal(root.get("data"), dia);
        List<Aula> aulas = aulaRepository.findAll(doUsuario.and(doDia), Sort.by("horaInicio"));
        boolean visaoEstudante = perfil != Perfil.PROFESSOR && estudanteId.isPresent();
        Map<UUID, MinhaPresenca> porAula = visaoEstudante
            ? presencasDoEstudante(estudanteId.get(), aulas)
            : Map.of();

        return aulas.stream()
            .map(aula -> AulaResponse.fromEntity(aula, porAula.get(aula.getId())))
            .toList();
    }

    private Map<UUID, MinhaPresenca> presencasDoEstudante(UUID estudanteId, List<Aula> aulas) {
        if (aulas.isEmpty()) {
            return Map.of();
        }
        Map<UUID, UUID> matriculaPorTurma = matriculaRepository
            .findByEstudanteIdAndSituacaoIn(estudanteId, List.of(MatriculaSituacao.ATIVA)).stream()
            .collect(Collectors.toMap(m -> m.getTurma().getId(), Matricula::getId, (primeira, segunda) -> primeira));
        Set<UUID> matriculaIds = new HashSet<>(matriculaPorTurma.values());
        Set<UUID> aulaIds = aulas.stream().map(Aula::getId).collect(Collectors.toSet());
        if (matriculaIds.isEmpty() || aulaIds.isEmpty()) {
            return Map.of();
        }
        return presencaRepository.findByMatriculaIdInAndAulaIdIn(matriculaIds, aulaIds).stream()
            .collect(Collectors.toMap(p -> p.getAula().getId(), MinhaPresenca::from, (primeira, segunda) -> primeira));
    }

    private Specification<Aula> turmasDoEstudante(UUID estudanteId) {
        return (root, query, cb) -> {
            Subquery<UUID> sub = query.subquery(UUID.class);
            Root<Matricula> m = sub.from(Matricula.class);
            sub.select(m.get("turma").get("id")).where(
                cb.equal(m.get("estudante").get("id"), estudanteId),
                cb.equal(m.get("situacao"), MatriculaSituacao.ATIVA));
            return root.get("turma").get("id").in(sub);
        };
    }
}
