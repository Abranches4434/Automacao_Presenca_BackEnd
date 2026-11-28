package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.PreRequisito;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PreRequisitoRepository extends JpaRepository<PreRequisito, UUID> {

    boolean existsByDisciplinaIdAndPreRequisitoId(UUID disciplinaId, UUID preRequisitoId);

    Optional<PreRequisito> findByDisciplinaIdAndPreRequisitoId(UUID disciplinaId, UUID preRequisitoId);

    @EntityGraph(attributePaths = {"preRequisito"})
    List<PreRequisito> findByDisciplinaId(UUID disciplinaId);

    /** Todas as arestas "disciplina exige pré-requisito" — base da detecção de ciclos (RN-PRQ-01). */
    @Query("select p.disciplina.id as disciplinaId, p.preRequisito.id as preRequisitoId from PreRequisito p")
    List<Aresta> findArestas();

    interface Aresta {
        UUID getDisciplinaId();
        UUID getPreRequisitoId();
    }
}
