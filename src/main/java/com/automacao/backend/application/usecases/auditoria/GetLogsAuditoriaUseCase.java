package com.automacao.backend.application.usecases.auditoria;

import com.automacao.backend.application.dto.auditoria.LogAuditoriaFilter;
import com.automacao.backend.application.dto.auditoria.LogAuditoriaResponse;
import com.automacao.backend.domain.LogAuditoria;
import com.automacao.backend.domain.repository.LogAuditoriaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** GET /auditoria (ADMIN) — filtros: entidade, entidadeId, usuarioId, acao, de, ate. Mais recentes primeiro. */
@AllArgsConstructor
@Service
public class GetLogsAuditoriaUseCase {

    private final LogAuditoriaRepository logAuditoriaRepository;

    @Transactional(readOnly = true)
    public Page<LogAuditoriaResponse> execute(LogAuditoriaFilter filter, Pageable pageable) {
        Pageable paginacao = pageable.getSort().isSorted()
            ? pageable
            : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "ocorridoEm"));
        return logAuditoriaRepository.findAll(buildSpec(filter), paginacao).map(LogAuditoriaResponse::fromEntity);
    }

    private Specification<LogAuditoria> buildSpec(LogAuditoriaFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (filter.entidade() != null && !filter.entidade().isBlank()) {
                    predicates.add(cb.equal(root.get("entidade"), filter.entidade().trim()));
                }
                if (filter.entidadeId() != null) {
                    predicates.add(cb.equal(root.get("entidadeId"), filter.entidadeId()));
                }
                if (filter.usuarioId() != null) {
                    predicates.add(cb.equal(root.get("usuarioId"), filter.usuarioId()));
                }
                if (filter.acao() != null) {
                    predicates.add(cb.equal(root.get("acao"), filter.acao()));
                }
                if (filter.de() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("ocorridoEm"), filter.de()));
                }
                if (filter.ate() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("ocorridoEm"), filter.ate()));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
