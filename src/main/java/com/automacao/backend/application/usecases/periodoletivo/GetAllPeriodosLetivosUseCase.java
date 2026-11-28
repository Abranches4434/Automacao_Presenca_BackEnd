package com.automacao.backend.application.usecases.periodoletivo;

import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoFilter;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class GetAllPeriodosLetivosUseCase {
    private final PeriodoLetivoRepository repository;
    private final Clock clock;

    public Page<PeriodoLetivoShortResponse> execute(PeriodoLetivoFilter filter, Pageable pageable) {
        return repository.findAll(buildSpec(filter), pageable).map(PeriodoLetivoShortResponse::fromEntity);
    }

    private Specification<PeriodoLetivo> buildSpec(PeriodoLetivoFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null) {
                if (filter.situacao() != null) {
                    predicates.add(cb.equal(root.get("situacao"), filter.situacao()));
                }
                if (Boolean.TRUE.equals(filter.corrente())) {
                    LocalDate hoje = LocalDate.now(clock);
                    predicates.add(cb.lessThanOrEqualTo(root.get("dataInicio"), hoje));
                    predicates.add(cb.greaterThanOrEqualTo(root.get("dataFim"), hoje));
                }
                if (filter.q() != null && !filter.q().isBlank()) {
                    String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                    predicates.add(cb.like(cb.lower(root.get("nome")), pattern));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
