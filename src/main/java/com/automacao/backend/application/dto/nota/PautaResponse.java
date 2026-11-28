package com.automacao.backend.application.dto.nota;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * GET /turmas/{id}/pauta — matriz aluno × avaliação (§8). {@code notas} de cada aluno segue a ordem de
 * {@code avaliacoes}; posição nula = nota não lançada.
 */
public record PautaResponse(
    UUID turmaId,
    BigDecimal somaPesos,
    List<ColunaAvaliacao> avaliacoes,
    List<LinhaAluno> alunos
) {
    public record ColunaAvaliacao(UUID avaliacaoId, String nome, BigDecimal peso, BigDecimal notaMaxima) { }

    public record LinhaAluno(
        UUID matriculaId,
        EstudanteResumoResponse estudante,
        List<BigDecimal> notas,
        BigDecimal mediaParcial,
        BigDecimal mediaFinal
    ) { }
}
