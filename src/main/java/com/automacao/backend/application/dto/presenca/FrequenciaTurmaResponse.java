package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** GET /turmas/{id}/frequencia — por matrícula ATIVA, com alerta de risco (RN-PRE-14). */
public record FrequenciaTurmaResponse(
    UUID turmaId,
    int cargaHorariaHoras,
    BigDecimal frequenciaMinima,
    int aulasEncerradas,
    List<FrequenciaAluno> alunos
) {
    public record FrequenciaAluno(UUID matriculaId, EstudanteResumoResponse estudante, FrequenciaResumoResponse frequencia) { }
}
