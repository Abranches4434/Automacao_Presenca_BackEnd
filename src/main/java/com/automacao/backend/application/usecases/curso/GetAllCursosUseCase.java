package com.automacao.backend.application.usecases.curso;

import com.automacao.backend.application.dto.curso.CursoFilter;
import com.automacao.backend.application.dto.curso.CursoShortResponse;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.repository.CursoRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class GetAllCursosUseCase {
    private final CursoRepository repository;

    public Page<CursoShortResponse> execute(CursoFilter filter, Pageable pageable) {
        return repository.findAll(buildSpec(filter), pageable).map(CursoShortResponse::fromEntity);
    }

    private Specification<Curso> buildSpec(CursoFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null && filter.q() != null && !filter.q().isBlank()) {
                String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("nome")), pattern),
                    cb.like(cb.lower(root.get("codigo")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
