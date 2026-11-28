package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Avaliacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AvaliacaoRepository extends JpaRepository<Avaliacao, UUID> {

    // RN-AVA-03
    boolean existsByTurmaIdAndNomeIgnoreCase(UUID turmaId, String nome);

    boolean existsByTurmaIdAndNomeIgnoreCaseAndIdNot(UUID turmaId, String nome, UUID id);

    @Query("select a from Avaliacao a where a.turma.id = :turmaId order by a.data asc nulls last, a.nome asc")
    List<Avaliacao> findByTurmaIdOrdenadas(@Param("turmaId") UUID turmaId);

    // RN-AVA-02: soma dos pesos das demais avaliações da turma
    @Query("""
        select coalesce(sum(a.peso), 0) from Avaliacao a
        where a.turma.id = :turmaId and (:ignoreId is null or a.id <> :ignoreId)
    """)
    BigDecimal somaPesos(@Param("turmaId") UUID turmaId, @Param("ignoreId") UUID ignoreId);

    @Override
    @EntityGraph(attributePaths = {"turma"})
    Optional<Avaliacao> findById(UUID id);
}
