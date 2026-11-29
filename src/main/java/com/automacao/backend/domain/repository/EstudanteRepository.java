package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EstudanteRepository extends JpaRepository<Estudante, UUID>, JpaSpecificationExecutor<Estudante> {
    @EntityGraph(attributePaths = {"usuario", "curso"})
    Optional<Estudante> findByUsuarioIdAndStatusTrue(UUID usuarioId);
    boolean existsByUsuario(Usuario usuario);
    boolean existsByUsuarioIdAndStatusTrue(UUID usuarioId);
    boolean existsByCursoIdAndStatusTrue(UUID cursoId);
    boolean existsByRegistroAcademico(String registroAcademico);

    @Query("select max(e.registroAcademico) from Estudante e where e.registroAcademico like concat(:anoPrefix, '%')")
    Optional<String> findMaxRegistroAcademicoByPrefix(@Param("anoPrefix") String anoPrefix);

    @Override
    @EntityGraph(attributePaths = {"usuario", "curso"})
    Page<Estudante> findAll(Specification<Estudante> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"usuario", "curso"})
    Optional<Estudante> findById(UUID id);
}
