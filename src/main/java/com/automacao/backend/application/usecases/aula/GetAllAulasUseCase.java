package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaFilter;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.repository.AulaRepository;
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

@AllArgsConstructor
@Service
public class GetAllAulasUseCase {

    private static final Sort ORDEM_PADRAO = Sort.by("data", "horaInicio");

    private final AulaRepository aulaRepository;

    @Transactional(readOnly = true)
    public Page<AulaResponse> execute(AulaFilter filter, Pageable pageable) {
        Pageable paginacao = pageable.getSort().isSorted()
            ? pageable
            : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), ORDEM_PADRAO);
        return aulaRepository.findAll(buildSpec(filter), paginacao).map(AulaResponse::fromEntity);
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
