package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.MatrizCurricular;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MatrizCurricularRepository extends JpaRepository<MatrizCurricular, UUID> {

    // RN-MTZ-01
    boolean existsByCursoIdAndDisciplinaId(UUID cursoId, UUID disciplinaId);

    /** RN-MAT-09 só é aplicada a cursos que já têm matriz cadastrada. */
    boolean existsByCursoId(UUID cursoId);

    @EntityGraph(attributePaths = {"disciplina"})
    List<MatrizCurricular> findByCursoIdOrderByPeriodoSugeridoAscDisciplinaCodigoAsc(UUID cursoId);

    @Override
    @EntityGraph(attributePaths = {"curso", "disciplina"})
    Optional<MatrizCurricular> findById(UUID id);
}
