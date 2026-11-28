package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.Nota;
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
public interface NotaRepository extends JpaRepository<Nota, UUID> {

    Optional<Nota> findByMatriculaIdAndAvaliacaoId(UUID matriculaId, UUID avaliacaoId);

    @EntityGraph(attributePaths = {"avaliacao"})
    List<Nota> findByMatriculaId(UUID matriculaId);

    @EntityGraph(attributePaths = {"matricula", "matricula.estudante", "matricula.estudante.usuario", "lancadaPor"})
    List<Nota> findByAvaliacaoId(UUID avaliacaoId);

    /** Todas as notas da turma (pauta e fechamento numa consulta). */
    @EntityGraph(attributePaths = {"avaliacao"})
    List<Nota> findByAvaliacaoTurmaId(UUID turmaId);

    // RN-AVA-05
    boolean existsByAvaliacaoId(UUID avaliacaoId);

    long countByAvaliacaoId(UUID avaliacaoId);

    // RN-AVA-04: maior nota já lançada (para validar redução da nota máxima)
    @Query("select max(n.valor) from Nota n where n.avaliacao.id = :avaliacaoId")
    Optional<BigDecimal> findMaiorValor(@Param("avaliacaoId") UUID avaliacaoId);

    @Override
    @EntityGraph(attributePaths = {"avaliacao", "avaliacao.turma", "matricula", "matricula.estudante", "matricula.estudante.usuario"})
    Optional<Nota> findById(UUID id);
}
