package com.automacao.backend.application.dto.matricula;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.turma.TurmaResumoResponse;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record MatriculaResponse(
    UUID id,
    EstudanteResumoResponse estudante,
    TurmaResumoResponse turma,
    MatriculaSituacao situacao,
    BigDecimal mediaFinal,
    BigDecimal frequenciaFinal,
    LocalDateTime matriculadaEm,
    LocalDateTime trancadaEm,
    LocalDateTime canceladaEm,
    String motivoCancelamento,
    boolean extracurricular
) {
    public static MatriculaResponse fromEntity(Matricula m) {
        return new MatriculaResponse(
            m.getId(),
            EstudanteResumoResponse.fromEntity(m.getEstudante()),
            TurmaResumoResponse.fromEntity(m.getTurma()),
            m.getSituacao(),
            m.getMediaFinal(),
            m.getFrequenciaFinal(),
            m.getMatriculadaEm(),
            m.getTrancadaEm(),
            m.getCanceladaEm(),
            m.getMotivoCancelamento(),
            Boolean.TRUE.equals(m.getExtracurricular())
        );
    }
}
