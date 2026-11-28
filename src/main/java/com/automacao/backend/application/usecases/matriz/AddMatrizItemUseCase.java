package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.dto.matriz.MatrizItemRequest;
import com.automacao.backend.application.dto.matriz.MatrizItemResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.MatrizCurricular;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.MatrizCurricularRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** POST /cursos/{cursoId}/matriz — RN-MTZ-01: (curso, disciplina) único e período sugerido ≤ duração do curso. */
@AllArgsConstructor
@Service
public class AddMatrizItemUseCase {

    private final MatrizCurricularRepository matrizRepository;
    private final CursoRepository cursoRepository;
    private final DisciplinaRepository disciplinaRepository;

    @Transactional
    public MatrizItemResponse execute(UUID cursoId, MatrizItemRequest request) {
        Curso curso = cursoRepository.findById(cursoId)
            .orElseThrow(() -> new NotFoundException("Curso não encontrado."));
        Disciplina disciplina = disciplinaRepository.findById(request.disciplinaId())
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));

        if (!Boolean.TRUE.equals(curso.getStatus()) || !Boolean.TRUE.equals(disciplina.getStatus())) {
            throw new BusinessRuleException("Curso e disciplina precisam estar ativos.");
        }
        if (matrizRepository.existsByCursoIdAndDisciplinaId(cursoId, disciplina.getId())) {
            throw new DataAlreadyRegistered("A disciplina já faz parte da matriz deste curso.");
        }
        validarPeriodo(request.periodoSugerido(), curso);

        MatrizCurricular item = new MatrizCurricular();
        item.setCurso(curso);
        item.setDisciplina(disciplina);
        item.setPeriodoSugerido(request.periodoSugerido());
        item.setObrigatoria(request.obrigatoria() == null || request.obrigatoria());
        matrizRepository.save(item);
        return MatrizItemResponse.fromEntity(item);
    }

    static void validarPeriodo(Integer periodoSugerido, Curso curso) {
        if (periodoSugerido > curso.getDuracaoSemestres()) {
            throw new BusinessRuleException(String.format(
                "O período sugerido (%d) excede a duração do curso (%d semestres).", periodoSugerido, curso.getDuracaoSemestres()));
        }
    }
}
