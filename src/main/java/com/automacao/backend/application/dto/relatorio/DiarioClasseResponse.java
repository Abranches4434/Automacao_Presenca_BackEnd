package com.automacao.backend.application.dto.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/**
 * Diário de classe (§8): matriz aluno × aula com marcas P (presente), F (falta), J (justificada) ou nulo
 * (sem registro), o conteúdo ministrado por aula e os totais por aluno. {@code marcas} segue a ordem de {@code aulas}.
 */
public record DiarioClasseResponse(
    UUID turmaId,
    String disciplinaNome,
    List<ColunaAula> aulas,
    List<LinhaAluno> alunos
) {
    public record ColunaAula(
        UUID aulaId,
        LocalDate data,
        LocalTime horaInicio,
        LocalTime horaFim,
        int duracaoMinutos,
        AulaStatus status,
        String conteudo
    ) { }

    public record LinhaAluno(
        UUID matriculaId,
        EstudanteResumoResponse estudante,
        MatriculaSituacao situacao,
        List<String> marcas,
        int minutosPresentes,
        int minutosDeFalta,
        BigDecimal frequenciaParcial
    ) { }
}
