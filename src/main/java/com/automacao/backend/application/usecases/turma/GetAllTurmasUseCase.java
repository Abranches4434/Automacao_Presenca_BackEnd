package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.turma.TurmaFilter;
import com.automacao.backend.application.dto.turma.TurmaResponse;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class GetAllTurmasUseCase {

    private final TurmaRepository turmaRepository;
    private final MatriculaRepository matriculaRepository;

    /**
     * Transacional porque {@link TurmaResponse} lê a coleção lazy {@code horarios} (open-in-view está desligado).
     * O carregamento é feito em lote via {@code hibernate.default_batch_fetch_size}, e a ocupação (RN-TUR-09)
     * vem de uma única consulta agrupada — sem N+1.
     */
    @Transactional(readOnly = true)
    public Page<TurmaResponse> execute(TurmaFilter filter, Pageable pageable) {
        Page<Turma> turmas = turmaRepository.findAll(buildSpec(filter), pageable);
        if (turmas.isEmpty()) {
            return turmas.map(t -> TurmaResponse.fromEntity(t, 0));
        }
        Map<UUID, Long> ocupacao = matriculaRepository.contarAtivasPorTurma(
                turmas.getContent().stream().map(Turma::getId).toList())
            .stream()
            .collect(Collectors.toMap(MatriculaRepository.OcupacaoTurma::getTurmaId, MatriculaRepository.OcupacaoTurma::getTotal));
        return turmas.map(t -> TurmaResponse.fromEntity(t, ocupacao.getOrDefault(t.getId(), 0L)));
    }

    private Specification<Turma> buildSpec(TurmaFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (filter.periodoLetivoId() != null) {
                    predicates.add(cb.equal(root.get("periodoLetivo").get("id"), filter.periodoLetivoId()));
                }
                if (filter.disciplinaId() != null) {
                    predicates.add(cb.equal(root.get("disciplina").get("id"), filter.disciplinaId()));
                }
                if (filter.professorId() != null) {
                    predicates.add(cb.equal(root.get("professor").get("id"), filter.professorId()));
                }
                if (filter.situacao() != null) {
                    predicates.add(cb.equal(root.get("situacao"), filter.situacao()));
                }
                if (filter.cursoId() != null) {
                    var matriz = query.subquery(java.util.UUID.class);
                    var item = matriz.from(com.automacao.backend.domain.MatrizCurricular.class);
                    matriz.select(item.get("disciplina").get("id")).where(cb.equal(item.get("curso").get("id"), filter.cursoId()));
                    predicates.add(root.get("disciplina").get("id").in(matriz));
                }
                if (filter.q() != null && !filter.q().isBlank()) {
                    String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                    predicates.add(cb.or(
                        cb.like(cb.lower(root.get("codigo")), pattern),
                        cb.like(cb.lower(root.get("disciplina").get("nome")), pattern),
                        cb.like(cb.lower(root.get("disciplina").get("codigo")), pattern)
                    ));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
