package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MatriculaRepository extends JpaRepository<Matricula, UUID>, JpaSpecificationExecutor<Matricula> {

    // RN-MAT-04 (s = CANCELADA): já existe matrícula vigente do estudante na turma
    boolean existsByEstudanteIdAndTurmaIdAndSituacaoNot(UUID estudanteId, UUID turmaId, MatriculaSituacao situacao);

    // RN-MAT-03 / RN-TUR-03 / RN-TUR-09: ocupação = apenas ATIVA
    long countByTurmaIdAndSituacao(UUID turmaId, MatriculaSituacao situacao);

    boolean existsByTurmaIdAndSituacao(UUID turmaId, MatriculaSituacao situacao);

    /** Lock da matrícula: serializa check-ins concorrentes do mesmo aluno sem travar a turma inteira. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Matricula m where m.estudante.id = :estudanteId and m.turma.id = :turmaId and m.situacao = :situacao")
    Optional<Matricula> findForUpdateByEstudanteAndTurma(
        @Param("estudanteId") UUID estudanteId,
        @Param("turmaId") UUID turmaId,
        @Param("situacao") MatriculaSituacao situacao);

    // RN-MAT-06: mesma disciplina no mesmo período
    boolean existsByEstudanteIdAndTurmaDisciplinaIdAndTurmaPeriodoLetivoIdAndSituacaoIn(
        UUID estudanteId, UUID disciplinaId, UUID periodoLetivoId, Collection<MatriculaSituacao> situacoes);

    // RN-MAT-07: disciplina já aprovada
    boolean existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(UUID estudanteId, UUID disciplinaId, MatriculaSituacao situacao);

    // RN-DES-02: matrícula vigente em turma não encerrada
    boolean existsByEstudanteIdAndSituacaoInAndTurmaSituacaoIn(
        UUID estudanteId, Collection<MatriculaSituacao> situacoes, Collection<TurmaSituacao> situacoesTurma);

    // Acesso do estudante às aulas/avaliações da turma
    boolean existsByEstudanteIdAndTurmaIdAndSituacaoIn(UUID estudanteId, UUID turmaId, Collection<MatriculaSituacao> situacoes);

    Optional<Matricula> findFirstByEstudanteIdAndTurmaIdAndSituacaoIn(
        UUID estudanteId, UUID turmaId, Collection<MatriculaSituacao> situacoes);

    @EntityGraph(attributePaths = {"estudante", "estudante.usuario"})
    List<Matricula> findByTurmaIdAndSituacao(UUID turmaId, MatriculaSituacao situacao);

    @EntityGraph(attributePaths = {"estudante", "estudante.usuario"})
    List<Matricula> findByTurmaIdAndSituacaoIn(UUID turmaId, Collection<MatriculaSituacao> situacoes);

    /** Histórico acadêmico: matrículas do estudante nas situações informadas, com turma/disciplina/período. */
    @EntityGraph(attributePaths = {"turma", "turma.disciplina", "turma.periodoLetivo"})
    List<Matricula> findByEstudanteIdAndSituacaoIn(UUID estudanteId, Collection<MatriculaSituacao> situacoes);

    @EntityGraph(attributePaths = {"turma", "turma.disciplina", "turma.periodoLetivo"})
    List<Matricula> findByEstudanteIdAndTurmaPeriodoLetivoIdAndSituacaoIn(
        UUID estudanteId, UUID periodoLetivoId, Collection<MatriculaSituacao> situacoes);

    /** Ocupação (matrículas ATIVA) de várias turmas de uma vez — evita N+1 na listagem de turmas. */
    @Query("""
        select m.turma.id as turmaId, count(m) as total from Matricula m
        where m.turma.id in :turmaIds
          and m.situacao = com.automacao.backend.domain.enums.MatriculaSituacao.ATIVA
        group by m.turma.id
    """)
    List<OcupacaoTurma> contarAtivasPorTurma(@Param("turmaIds") Collection<UUID> turmaIds);

    @Override
    @EntityGraph(attributePaths = {"estudante", "estudante.usuario", "turma", "turma.disciplina", "turma.periodoLetivo",
        "turma.professor", "turma.professor.usuario"})
    Page<Matricula> findAll(Specification<Matricula> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"estudante", "estudante.usuario", "turma", "turma.disciplina", "turma.periodoLetivo",
        "turma.professor", "turma.professor.usuario"})
    Optional<Matricula> findById(UUID id);

    interface OcupacaoTurma {
        UUID getTurmaId();
        long getTotal();
    }
}
