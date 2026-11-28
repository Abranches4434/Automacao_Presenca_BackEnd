package com.automacao.backend.application.usecases.disciplina;

import com.automacao.backend.application.dto.disciplina.DisciplinaFilter;
import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.repository.DisciplinaRepository;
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
public class GetAllDisciplinasUseCase {
    private final DisciplinaRepository repository;

    public Page<DisciplinaShortResponse> execute(DisciplinaFilter filter, Pageable pageable) {
        return repository.findAll(buildSpec(filter), pageable).map(DisciplinaShortResponse::fromEntity);
    }

    private Specification<Disciplina> buildSpec(DisciplinaFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null && filter.q() != null && !filter.q().isBlank()) {
                String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("codigo")), pattern),
                    cb.like(cb.lower(root.get("nome")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
