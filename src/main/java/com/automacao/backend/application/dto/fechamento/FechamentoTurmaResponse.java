package com.automacao.backend.application.dto.fechamento;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record FechamentoTurmaResponse(
    UUID turmaId,
    LocalDateTime encerradaEm,
    List<ResultadoAluno> resultados,
    long aprovados,
    long reprovadosNota,
    long reprovadosFalta
) {
    public record ResultadoAluno(
        UUID matriculaId,
        EstudanteResumoResponse estudante,
        BigDecimal mediaFinal,
        BigDecimal frequenciaFinal,
        MatriculaSituacao situacao
    ) { }
}
