package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.TurmaSituacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TurmaRepository extends JpaRepository<Turma, UUID>, JpaSpecificationExecutor<Turma> {

    boolean existsByDisciplinaIdAndPeriodoLetivoIdAndCodigo(UUID disciplinaId, UUID periodoLetivoId, String codigo);

    boolean existsByDisciplinaIdAndPeriodoLetivoIdAndCodigoAndIdNot(UUID disciplinaId, UUID periodoLetivoId, String codigo, UUID id);

    boolean existsByDisciplinaIdAndSituacaoIn(UUID disciplinaId, Collection<TurmaSituacao> situacoes);

    boolean existsByProfessorIdAndSituacaoIn(UUID professorId, Collection<TurmaSituacao> situacoes);

    boolean existsByPeriodoLetivoIdAndSituacaoIn(UUID periodoLetivoId, Collection<TurmaSituacao> situacoes);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Turma t where t.id = :id")
    Optional<Turma> findByIdForUpdate(@Param("id") UUID id);

    @Override
    @EntityGraph(attributePaths = {"disciplina", "periodoLetivo", "professor", "professor.usuario"})
    Page<Turma> findAll(Specification<Turma> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"disciplina", "periodoLetivo", "professor", "professor.usuario", "horarios"})
    Optional<Turma> findById(UUID id);
}
