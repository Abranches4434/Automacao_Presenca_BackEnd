package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Linha do tempo de presença de uma matrícula + resumo (§8 — frequência do aluno por turma). */
public record FrequenciaMatriculaResponse(
    UUID matriculaId,
    MatriculaSituacao situacaoMatricula,
    EstudanteResumoResponse estudante,
    UUID turmaId,
    String disciplinaNome,
    FrequenciaResumoResponse resumo,
    List<AulaFrequencia> aulas
) {
    /** {@code situacao} nula = aula ainda sem registro para o aluno. */
    public record AulaFrequencia(
        UUID aulaId,
        LocalDate data,
        LocalTime horaInicio,
        LocalTime horaFim,
        int duracaoMinutos,
        AulaStatus statusAula,
        PresencaSituacao situacao,
        PresencaOrigem origem,
        LocalDateTime registradaEm,
        String justificativa
    ) { }
}
