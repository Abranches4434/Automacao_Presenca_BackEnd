package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AulaRepository extends JpaRepository<Aula, UUID>, JpaSpecificationExecutor<Aula> {

    boolean existsByTurmaId(UUID turmaId);

    // RN-AUL-03: idempotência da geração
    boolean existsByHorarioAulaIdAndData(UUID horarioAulaId, LocalDate data);

    /** Todas as aulas regulares (com horário) da turma — base para geração/reconciliação. */
    @EntityGraph(attributePaths = {"horarioAula"})
    List<Aula> findByTurmaIdAndHorarioAulaIsNotNull(UUID turmaId);

    List<Aula> findByTurmaIdAndDataBetweenOrderByDataAscHoraInicioAsc(UUID turmaId, LocalDate de, LocalDate ate);

    // RN-AUL-06 / RN-TUR-07
    List<Aula> findByTurmaIdAndStatusAndDataGreaterThanEqual(UUID turmaId, AulaStatus status, LocalDate data);

    // Fechamento da turma (F8)
    List<Aula> findByTurmaIdAndStatusInAndDataLessThanEqual(UUID turmaId, Collection<AulaStatus> status, LocalDate data);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Aula a where a.id = :id")
    Optional<Aula> findByIdForUpdate(@Param("id") UUID id);

    /** Turmas (nas situações informadas) que já possuem aulas geradas — alvo das reconciliações automáticas. */
    @Query("""
        select distinct t from Aula a join a.turma t
        where t.situacao in :situacoes
          and (:periodoId is null or t.periodoLetivo.id = :periodoId)
    """)
    List<Turma> findTurmasComAulas(
        @Param("situacoes") Collection<TurmaSituacao> situacoes,
        @Param("periodoId") UUID periodoId
    );

    // RN-AUL-05: conflito do professor em uma data específica (aulas não canceladas de turmas ativas)
    @Query("""
        select count(a) > 0 from Aula a join a.turma t
        where t.professor.id = :professorId
          and t.situacao in :situacoes
          and a.status <> com.automacao.backend.domain.enums.AulaStatus.CANCELADA
          and a.data = :data
          and a.horaInicio < :fim
          and a.horaFim > :inicio
          and (:ignoreTurmaId is null or t.id <> :ignoreTurmaId)
          and (:ignoreAulaId is null or a.id <> :ignoreAulaId)
    """)
    boolean existsConflitoProfessorNaData(
        @Param("professorId") UUID professorId,
        @Param("situacoes") Collection<TurmaSituacao> situacoes,
        @Param("data") LocalDate data,
        @Param("inicio") LocalTime inicio,
        @Param("fim") LocalTime fim,
        @Param("ignoreTurmaId") UUID ignoreTurmaId,
        @Param("ignoreAulaId") UUID ignoreAulaId
    );

    // RN-AUL-05: conflito de sala em uma data específica
    @Query("""
        select count(a) > 0 from Aula a join a.turma t
        where lower(a.sala) = lower(:sala)
          and t.situacao in :situacoes
          and a.status <> com.automacao.backend.domain.enums.AulaStatus.CANCELADA
          and a.data = :data
          and a.horaInicio < :fim
          and a.horaFim > :inicio
          and (:ignoreAulaId is null or a.id <> :ignoreAulaId)
    """)
    boolean existsConflitoSalaNaData(
        @Param("sala") String sala,
        @Param("situacoes") Collection<TurmaSituacao> situacoes,
        @Param("data") LocalDate data,
        @Param("inicio") LocalTime inicio,
        @Param("fim") LocalTime fim,
        @Param("ignoreAulaId") UUID ignoreAulaId
    );

    @Query("""
        select coalesce(sum(a.duracaoMinutos), 0) from Aula a
        where a.turma.id = :turmaId
          and a.status = com.automacao.backend.domain.enums.AulaStatus.ENCERRADA
    """)
    long somaMinutosEncerradas(@Param("turmaId") UUID turmaId);

    /** Aulas da turma ordenadas — base da linha do tempo de frequência e do diário. */
    List<Aula> findByTurmaIdOrderByDataAscHoraInicioAsc(UUID turmaId);

    // RN-PRE-06: chamadas abertas cujo prazo expirou antes do limite (job de encerramento)
    @Query("""
        select a.id from Aula a
        where a.status = com.automacao.backend.domain.enums.AulaStatus.CHAMADA_ABERTA
          and a.chamadaExpiraEm < :limite
    """)
    List<UUID> findIdsChamadasExpiradas(@Param("limite") java.time.LocalDateTime limite);

    @Override
    Page<Aula> findAll(Specification<Aula> spec, Pageable pageable);
}
