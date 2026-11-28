package com.automacao.backend.application.usecases.dianaoletivo;

import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoFilter;
import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoResponse;
import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class GetAllDiasNaoLetivosUseCase {

    private final DiaNaoLetivoRepository diaNaoLetivoRepository;

    public Page<DiaNaoLetivoResponse> execute(DiaNaoLetivoFilter filter, Pageable pageable) {
        return diaNaoLetivoRepository.findAll(buildSpec(filter), pageable)
            .map(DiaNaoLetivoResponse::fromEntity);
    }

    private Specification<DiaNaoLetivo> buildSpec(DiaNaoLetivoFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter != null) {
                if (filter.periodoLetivoId() != null) {
                    predicates.add(cb.or(
                        cb.equal(root.get("periodoLetivo").get("id"), filter.periodoLetivoId()),
                        cb.isNull(root.get("periodoLetivo"))
                    ));
                }
                if (filter.ano() != null) {
                    LocalDate inicio = LocalDate.of(filter.ano(), 1, 1);
                    LocalDate fim = LocalDate.of(filter.ano(), 12, 31);
                    predicates.add(cb.between(root.get("data"), inicio, fim));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
