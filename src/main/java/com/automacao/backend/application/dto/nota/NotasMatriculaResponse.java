package com.automacao.backend.application.dto.nota;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.enums.TipoAvaliacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * GET /matriculas/{id}/notas — notas por avaliação e médias (§5.14).
 *
 * @param mediaParcial média sobre as avaliações com nota lançada (nula se nenhuma)
 * @param mediaFinal   média considerando avaliação sem nota = 0 (projeção da média final)
 */
public record NotasMatriculaResponse(
    UUID matriculaId,
    EstudanteResumoResponse estudante,
    UUID turmaId,
    String disciplinaNome,
    List<NotaDetalhe> avaliacoes,
    BigDecimal somaPesos,
    BigDecimal mediaParcial,
    BigDecimal mediaFinal
) {
    /** {@code valor} nulo = nota ainda não lançada. */
    public record NotaDetalhe(
        UUID avaliacaoId,
        String nome,
        TipoAvaliacao tipo,
        LocalDate data,
        BigDecimal peso,
        BigDecimal notaMaxima,
        BigDecimal valor
    ) { }
}
