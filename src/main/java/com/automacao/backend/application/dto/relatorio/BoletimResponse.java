package com.automacao.backend.application.dto.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.nota.NotasMatriculaResponse.NotaDetalhe;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Boletim do período (§8). Para turma encerrada, média/frequência finais são as gravadas no fechamento;
 * para turma em curso, são projeções (avaliação sem nota = 0; frequência máxima ainda atingível).
 */
public record BoletimResponse(
    EstudanteResumoResponse estudante,
    PeriodoLetivoShortResponse periodo,
    List<ItemBoletim> disciplinas
) {
    public record ItemBoletim(
        UUID matriculaId,
        UUID turmaId,
        String turmaCodigo,
        String disciplinaCodigo,
        String disciplinaNome,
        MatriculaSituacao situacao,
        List<NotaDetalhe> notas,
        BigDecimal mediaParcial,
        BigDecimal mediaFinal,
        BigDecimal frequenciaParcial,
        BigDecimal frequenciaFinal
    ) { }
}
