package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.enums.TurmaSituacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface HorarioAulaRepository extends JpaRepository<HorarioAula, UUID> {

    List<HorarioAula> findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(UUID turmaId);

    List<HorarioAula> findByTurmaIdOrderByDiaSemanaAscHoraInicioAsc(UUID turmaId);

    long countByTurmaIdAndStatusTrue(UUID turmaId);

    // RN-HOR-02: Conflito dentro da mesma turma
    @Query("""
        select count(h) > 0 from HorarioAula h
        where h.turma.id = :turmaId
          and h.status = true
          and h.diaSemana = :dia
          and h.horaInicio < :fim
          and h.horaFim > :inicio
          and (:ignoreId is null or h.id <> :ignoreId)
    """)
    boolean existsSobreposicaoNaTurma(
        @Param("turmaId") UUID turmaId,
        @Param("dia") DayOfWeek dia,
        @Param("inicio") LocalTime inicio,
        @Param("fim") LocalTime fim,
        @Param("ignoreId") UUID ignoreId
    );

    // RN-HOR-03: Conflito de professor em turmas ativas do mesmo período
    @Query("""
        select count(h) > 0 from HorarioAula h
        join h.turma t
        where t.professor.id = :professorId
          and t.periodoLetivo.id = :periodoId
          and t.situacao in :situacoes
          and h.status = true
          and h.diaSemana = :dia
          and h.horaInicio < :fim
          and h.horaFim > :inicio
          and (:ignoreTurmaId is null or t.id <> :ignoreTurmaId)
          and (:ignoreHorarioId is null or h.id <> :ignoreHorarioId)
    """)
    boolean existsConflitoProfessor(
        @Param("professorId") UUID professorId,
        @Param("periodoId") UUID periodoId,
        @Param("situacoes") Collection<TurmaSituacao> situacoes,
        @Param("dia") DayOfWeek dia,
        @Param("inicio") LocalTime inicio,
        @Param("fim") LocalTime fim,
        @Param("ignoreTurmaId") UUID ignoreTurmaId,
        @Param("ignoreHorarioId") UUID ignoreHorarioId
    );

    // RN-HOR-04: Conflito de sala no mesmo período/dia
    @Query("""
        select count(h) > 0 from HorarioAula h
        join h.turma t
        where lower(h.sala) = lower(:sala)
          and t.periodoLetivo.id = :periodoId
          and t.situacao in :situacoes
          and h.status = true
          and h.diaSemana = :dia
          and h.horaInicio < :fim
          and h.horaFim > :inicio
          and (:ignoreHorarioId is null or h.id <> :ignoreHorarioId)
    """)
    boolean existsConflitoSala(
        @Param("sala") String sala,
        @Param("periodoId") UUID periodoId,
        @Param("situacoes") Collection<TurmaSituacao> situacoes,
        @Param("dia") DayOfWeek dia,
        @Param("inicio") LocalTime inicio,
        @Param("fim") LocalTime fim,
        @Param("ignoreHorarioId") UUID ignoreHorarioId
    );
}
