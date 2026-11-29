package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaFilter;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.aula.AulaResponse.MinhaPresenca;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class GetAllAulasUseCase {

    private static final Sort ORDEM_PADRAO = Sort.by("data", "horaInicio");
    private static final List<MatriculaSituacao> SITUACOES_VINCULADAS = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.TRANCADA,
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public Page<AulaResponse> execute(AulaFilter filter, Pageable pageable) {
        Pageable paginacao = pageable.getSort().isSorted()
            ? pageable
            : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_PADRAO);

        Specification<Aula> spec = buildSpec(filter);
        boolean visaoEstudante = !currentUser.isAdmin() && !currentUser.isProfessor();
        if (visaoEstudante) {
            // §4.4 (👤): estudante só enxerga aulas das turmas em que está matriculado
            UUID estudanteId = currentUser.estudanteId()
                .orElseThrow(() -> new ForbiddenOperationException("Acesso restrito a estudantes matriculados."));
            spec = spec.and(somenteTurmasDoEstudante(estudanteId));
        }

        Page<Aula> pagina = aulaRepository.findAll(spec, paginacao);
        Map<UUID, MinhaPresenca> porAula = visaoEstudante
            ? presencasDoEstudante(currentUser.estudanteId().orElseThrow(), pagina.getContent())
            : Map.of();

        return pagina.map(aula -> AulaResponse.fromEntity(aula, porAula.get(aula.getId())));
    }

    private Map<UUID, MinhaPresenca> presencasDoEstudante(UUID estudanteId, List<Aula> aulas) {
        if (aulas.isEmpty()) {
            return Map.of();
        }
        Map<UUID, UUID> matriculaPorTurma = matriculaRepository
            .findByEstudanteIdAndSituacaoIn(estudanteId, SITUACOES_VINCULADAS).stream()
            .collect(Collectors.toMap(m -> m.getTurma().getId(), Matricula::getId, (primeira, segunda) -> primeira));
        Set<UUID> matriculaIds = new HashSet<>(matriculaPorTurma.values());
        Set<UUID> aulaIds = aulas.stream().map(Aula::getId).collect(Collectors.toSet());
        if (matriculaIds.isEmpty() || aulaIds.isEmpty()) {
            return Map.of();
        }
        return presencaRepository.findByMatriculaIdInAndAulaIdIn(matriculaIds, aulaIds).stream()
            .collect(Collectors.toMap(p -> p.getAula().getId(), MinhaPresenca::from, (primeira, segunda) -> primeira));
    }

    private Specification<Aula> somenteTurmasDoEstudante(UUID estudanteId) {
        return (root, query, cb) -> {
            Subquery<UUID> matriculas = query.subquery(UUID.class);
            Root<Matricula> m = matriculas.from(Matricula.class);
            matriculas.select(m.get("turma").get("id")).where(
                cb.equal(m.get("estudante").get("id"), estudanteId),
                cb.notEqual(m.get("situacao"), MatriculaSituacao.CANCELADA)
            );
            return root.get("turma").get("id").in(matriculas);
        };
    }

    private Specification<Aula> buildSpec(AulaFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (filter.turmaId() != null) {
                    predicates.add(cb.equal(root.get("turma").get("id"), filter.turmaId()));
                }
                if (filter.de() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("data"), filter.de()));
                }
                if (filter.ate() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("data"), filter.ate()));
                }
                if (filter.status() != null) {
                    predicates.add(cb.equal(root.get("status"), filter.status()));
                }
                if (filter.tipo() != null) {
                    predicates.add(cb.equal(root.get("tipo"), filter.tipo()));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
