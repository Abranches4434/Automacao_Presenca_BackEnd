package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.DiaNaoLetivo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DiaNaoLetivoRepository extends JpaRepository<DiaNaoLetivo, UUID>, JpaSpecificationExecutor<DiaNaoLetivo> {

    boolean existsByDataAndPeriodoLetivoId(LocalDate data, UUID periodoLetivoId);

    boolean existsByDataAndPeriodoLetivoIsNull(LocalDate data);

    boolean existsByDataAndPeriodoLetivoIdAndIdNot(LocalDate data, UUID periodoLetivoId, UUID id);

    boolean existsByDataAndPeriodoLetivoIsNullAndIdNot(LocalDate data, UUID id);

    @Query("""
        select d from DiaNaoLetivo d
        where d.periodoLetivo.id = :periodoId or d.periodoLetivo is null
        order by d.data asc
    """)
    List<DiaNaoLetivo> findAplicaveisAoPeriodo(@Param("periodoId") UUID periodoId);

    @Override
    @EntityGraph(attributePaths = {"periodoLetivo"})
    Page<DiaNaoLetivo> findAll(Specification<DiaNaoLetivo> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"periodoLetivo"})
    Optional<DiaNaoLetivo> findById(UUID id);
}
