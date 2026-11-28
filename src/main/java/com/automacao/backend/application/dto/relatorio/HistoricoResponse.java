package com.automacao.backend.application.dto.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Histórico acadêmico (§8): matrículas encerradas (com resultado), agrupadas por período. */
public record HistoricoResponse(
    EstudanteResumoResponse estudante,
    List<PeriodoHistorico> periodos,
    int cargaHorariaAprovada,
    /* D-20: média final ponderada pela carga horária (nulo se nenhuma disciplina encerrada) */
    BigDecimal coeficienteRendimento
) {
    public record PeriodoHistorico(UUID periodoLetivoId, String nome, LocalDate dataInicio, List<ItemHistorico> disciplinas) { }

    public record ItemHistorico(
        UUID matriculaId,
        String disciplinaCodigo,
        String disciplinaNome,
        int cargaHoraria,
        BigDecimal mediaFinal,
        BigDecimal frequenciaFinal,
        MatriculaSituacao situacao
    ) { }
}
