package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.repository.MatriculaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Listagem com filtros (estudante, turma, período, situação). A posse é garantida por quem chama:
 * ADMIN lista tudo; /turmas/{id}/matriculas fixa a turma; /me/matriculas fixa o estudante.
 */
@AllArgsConstructor
@Service
public class GetAllMatriculasUseCase {

    private final MatriculaRepository matriculaRepository;

    @Transactional(readOnly = true)
    public Page<MatriculaResponse> execute(MatriculaFilter filter, Pageable pageable) {
        return matriculaRepository.findAll(buildSpec(filter), pageable).map(MatriculaResponse::fromEntity);
    }

    private Specification<Matricula> buildSpec(MatriculaFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (filter.estudanteId() != null) {
                    predicates.add(cb.equal(root.get("estudante").get("id"), filter.estudanteId()));
                }
                if (filter.turmaId() != null) {
                    predicates.add(cb.equal(root.get("turma").get("id"), filter.turmaId()));
                }
                if (filter.periodoLetivoId() != null) {
                    predicates.add(cb.equal(root.get("turma").get("periodoLetivo").get("id"), filter.periodoLetivoId()));
                }
                if (filter.situacao() != null) {
                    predicates.add(cb.equal(root.get("situacao"), filter.situacao()));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
