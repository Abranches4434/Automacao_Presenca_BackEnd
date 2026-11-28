package com.automacao.backend.application.usecases.estudante;

import com.automacao.backend.application.dto.estudante.EstudanteFilter;
import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.repository.EstudanteRepository;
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
public class GetAllEstudantesUseCase {
    private final EstudanteRepository repository;

    public Page<EstudanteShortResponse> execute(EstudanteFilter filter, Pageable pageable) {
        return repository.findAll(buildSpec(filter), pageable).map(EstudanteShortResponse::fromEntity);
    }

    private Specification<Estudante> buildSpec(EstudanteFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null) {
                if (filter.cursoId() != null) {
                    predicates.add(cb.equal(root.get("curso").get("id"), filter.cursoId()));
                }
                if (filter.situacaoAcademica() != null) {
                    predicates.add(cb.equal(root.get("situacaoAcademica"), filter.situacaoAcademica()));
                }
                if (filter.q() != null && !filter.q().isBlank()) {
                    String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                    predicates.add(cb.or(
                        cb.like(cb.lower(root.get("usuario").get("nome")), pattern),
                        cb.like(cb.lower(root.get("registroAcademico")), pattern),
                        cb.like(root.get("usuario").get("cpf"), pattern)
                    ));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
