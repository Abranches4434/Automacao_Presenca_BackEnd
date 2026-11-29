package com.automacao.backend.application.dto.aula;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/** O código da chamada nunca é exposto nesta resposta (RN-PRE-05). */
public record AulaResponse(
    UUID id,
    UUID turmaId,
    String disciplinaNome,
    String turmaCodigo,
    UUID horarioAulaId,
    LocalDate data,
    LocalTime horaInicio,
    LocalTime horaFim,
    int duracaoMinutos,
    String sala,
    AulaTipo tipo,
    AulaStatus status,
    String conteudo,
    String motivoCancelamento,
    LocalDateTime chamadaExpiraEm
) {
    public static AulaResponse fromEntity(Aula aula) {
        return new AulaResponse(
            aula.getId(),
            aula.getTurma() != null ? aula.getTurma().getId() : null,
            aula.getTurma() != null && aula.getTurma().getDisciplina() != null
                ? aula.getTurma().getDisciplina().getNome() : null,
            aula.getTurma() != null ? aula.getTurma().getCodigo() : null,
            aula.getHorarioAula() != null ? aula.getHorarioAula().getId() : null,
            aula.getData(),
            aula.getHoraInicio(),
            aula.getHoraFim(),
            aula.getDuracaoMinutos() != null ? aula.getDuracaoMinutos() : 0,
            aula.getSala(),
            aula.getTipo(),
            aula.getStatus(),
            aula.getConteudo(),
            aula.getMotivoCancelamento(),
            aula.getChamadaExpiraEm()
        );
    }
}
