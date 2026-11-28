package com.automacao.backend.application.dto.turma;

import com.automacao.backend.application.dto.horarioaula.HorarioAulaResponse;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.TurmaSituacao;

import java.util.List;
import java.util.UUID;

/** Visão resumida da turma usada em matrículas (inclui os horários ativos). */
public record TurmaResumoResponse(
    UUID id,
    String codigo,
    TurmaSituacao situacao,
    UUID disciplinaId,
    String disciplinaCodigo,
    String disciplinaNome,
    UUID periodoLetivoId,
    String periodoLetivoNome,
    String professorNome,
    List<HorarioAulaResponse> horarios
) {
    public static TurmaResumoResponse fromEntity(Turma turma) {
        return new TurmaResumoResponse(
            turma.getId(),
            turma.getCodigo(),
            turma.getSituacao(),
            turma.getDisciplina().getId(),
            turma.getDisciplina().getCodigo(),
            turma.getDisciplina().getNome(),
            turma.getPeriodoLetivo().getId(),
            turma.getPeriodoLetivo().getNome(),
            turma.getProfessor() != null && turma.getProfessor().getUsuario() != null
                ? turma.getProfessor().getUsuario().getNome() : null,
            TurmaResponse.horariosAtivos(turma)
        );
    }
}
