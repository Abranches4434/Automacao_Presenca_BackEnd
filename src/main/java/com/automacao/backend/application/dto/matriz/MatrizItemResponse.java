package com.automacao.backend.application.dto.matriz;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.domain.MatrizCurricular;

import java.util.UUID;

public record MatrizItemResponse(
    UUID id,
    UUID cursoId,
    DisciplinaShortResponse disciplina,
    Integer periodoSugerido,
    boolean obrigatoria
) {
    public static MatrizItemResponse fromEntity(MatrizCurricular m) {
        return new MatrizItemResponse(m.getId(), m.getCurso().getId(), DisciplinaShortResponse.fromEntity(m.getDisciplina()),
            m.getPeriodoSugerido(), Boolean.TRUE.equals(m.getObrigatoria()));
    }
}
