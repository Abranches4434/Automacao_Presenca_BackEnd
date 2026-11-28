package com.automacao.backend.application.usecases.professor;

import com.automacao.backend.application.dto.professor.ProfessorFilter;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.repository.ProfessorRepository;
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
public class GetAllProfessoresUseCase {
    private final ProfessorRepository repository;

    public Page<ProfessorShortResponse> execute(ProfessorFilter filter, Pageable pageable) {
        return repository.findAll(buildSpec(filter), pageable).map(ProfessorShortResponse::fromEntity);
    }

    private Specification<Professor> buildSpec(ProfessorFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null) {
                if (filter.departamento() != null && !filter.departamento().isBlank()) {
                    predicates.add(cb.equal(cb.lower(root.get("departamento")), filter.departamento().trim().toLowerCase()));
                }
                if (filter.q() != null && !filter.q().isBlank()) {
                    String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                    predicates.add(cb.or(
                        cb.like(cb.lower(root.get("usuario").get("nome")), pattern),
                        cb.like(cb.lower(root.get("registro")), pattern)
                    ));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
