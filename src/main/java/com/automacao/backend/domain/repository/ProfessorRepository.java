package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProfessorRepository extends JpaRepository<Professor, UUID>, JpaSpecificationExecutor<Professor> {
    @EntityGraph(attributePaths = {"usuario"})
    Optional<Professor> findByUsuarioIdAndStatusTrue(UUID usuarioId);
    boolean existsByUsuario(Usuario usuario);
    boolean existsByUsuarioIdAndStatusTrue(UUID usuarioId);
    boolean existsByRegistro(String registro);
    boolean existsByRegistroAndIdNot(String registro, UUID id);

    @Override
    @EntityGraph(attributePaths = {"usuario"})
    Page<Professor> findAll(Specification<Professor> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"usuario"})
    Optional<Professor> findById(UUID id);
}
