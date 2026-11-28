package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.dto.usuario.UsuarioFilter;
import com.automacao.backend.application.dto.usuario.UsuarioShortResponse;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.UsuarioRepository;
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
public class GetAllUsuariosUseCase {
    private final UsuarioRepository repository;

    public Page<UsuarioShortResponse> execute(UsuarioFilter filter, Pageable pageable) {
        Specification<Usuario> spec = buildSpec(filter);
        return repository.findAll(spec, pageable).map(UsuarioShortResponse::fromEntity);
    }

    private Specification<Usuario> buildSpec(UsuarioFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            boolean status = (filter != null && filter.status() != null) ? filter.status() : true;
            predicates.add(cb.equal(root.get("status"), status));

            if (filter != null) {
                if (filter.administrador() != null) {
                    predicates.add(cb.equal(root.get("administrador"), filter.administrador()));
                }
                if (filter.q() != null && !filter.q().isBlank()) {
                    String pattern = "%" + filter.q().trim().toLowerCase() + "%";
                    predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nome")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                    ));
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
