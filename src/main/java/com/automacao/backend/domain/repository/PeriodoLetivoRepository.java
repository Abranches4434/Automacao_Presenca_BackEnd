package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.PeriodoLetivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface PeriodoLetivoRepository extends JpaRepository<PeriodoLetivo, UUID>, JpaSpecificationExecutor<PeriodoLetivo> {
    boolean existsByNome(String nome);
    boolean existsByNomeAndIdNot(String nome, UUID id);

    /**
     * RN-PER-06: períodos ativos cuja vigência inclui a data. Como sobreposição é permitida (D-08),
     * pode haver mais de um — os EM_ANDAMENTO vêm primeiro.
     */
    @Query("""
        select p from PeriodoLetivo p
        where p.status = true and p.dataInicio <= :data and p.dataFim >= :data
        order by case when p.situacao = com.automacao.backend.domain.enums.PeriodoSituacao.EM_ANDAMENTO then 0 else 1 end,
                 p.dataInicio
    """)
    List<PeriodoLetivo> findCorrentes(@Param("data") LocalDate data);
}
