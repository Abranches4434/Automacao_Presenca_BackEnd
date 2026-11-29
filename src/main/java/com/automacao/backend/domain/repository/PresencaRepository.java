package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Presenca;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface PresencaRepository extends JpaRepository<Presenca, UUID> {

    Optional<Presenca> findByAulaIdAndMatriculaId(UUID aulaId, UUID matriculaId);

    @EntityGraph(attributePaths = {"matricula", "matricula.estudante", "matricula.estudante.usuario"})
    List<Presenca> findByAulaId(UUID aulaId);

    @EntityGraph(attributePaths = {"aula"})
    List<Presenca> findByMatriculaId(UUID matriculaId);

    /** Presenças do estudante nas aulas da página — evita N+1 ao montar minhaPresenca. */
    @EntityGraph(attributePaths = {"aula"})
    List<Presenca> findByMatriculaIdInAndAulaIdIn(Collection<UUID> matriculaIds, Collection<UUID> aulaIds);

    /** Todas as presenças das aulas da turma (frequência da turma em uma consulta). */
    @EntityGraph(attributePaths = {"aula"})
    List<Presenca> findByAulaTurmaId(UUID turmaId);

    boolean existsByAulaId(UUID aulaId);

    /** Aulas (do conjunto informado) que já têm presença — não podem ser removidas na reconciliação. */
    @Query("select distinct p.aula.id from Presenca p where p.aula.id in :aulaIds")
    Set<UUID> findAulaIdsComPresenca(@Param("aulaIds") Collection<UUID> aulaIds);

    @Override
    @EntityGraph(attributePaths = {"aula", "aula.turma", "matricula", "matricula.estudante", "matricula.estudante.usuario"})
    Optional<Presenca> findById(UUID id);
}
