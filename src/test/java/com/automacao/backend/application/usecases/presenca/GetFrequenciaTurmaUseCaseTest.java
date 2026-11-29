package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetFrequenciaTurmaUseCaseTest {

    @Mock private TurmaRepository turmaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private AulaRepository aulaRepository;
    @Mock private CalculoAcademicoService calculoAcademicoService;
    @Mock private TurmaAccessPolicy turmaAccessPolicy;

    @Test
    void deveContarAulasPresentesPorMatriculaSemIncluirJustificadas() {
        Turma turma = turma();
        Matricula matricula = matricula(turma);
        Aula a1 = aula(turma);
        Aula a2 = aula(turma);

        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));
        when(presencaRepository.findByAulaTurmaId(turma.getId())).thenReturn(List.of(
            presenca(matricula, a1, PresencaSituacao.PRESENTE),
            presenca(matricula, a2, PresencaSituacao.JUSTIFICADA)));
        when(matriculaRepository.findByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA))
            .thenReturn(List.of(matricula));
        when(aulaRepository.findByTurmaIdOrderByDataAscHoraInicioAsc(turma.getId())).thenReturn(List.of(a1, a2));
        when(calculoAcademicoService.calcularFrequencia(any(), anyInt())).thenReturn(new FrequenciaCalculada(
            0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, false));

        var resposta = new GetFrequenciaTurmaUseCase(
            turmaRepository,
            matriculaRepository,
            presencaRepository,
            aulaRepository,
            calculoAcademicoService,
            turmaAccessPolicy,
            new AcademicoProperties()
        ).execute(turma.getId());

        var frequencia = resposta.alunos().get(0).frequencia();
        assertEquals(2, frequencia.totalAulas());
        assertEquals(1, frequencia.aulasPresentes());
        assertEquals(2, resposta.aulasEncerradas());
    }

    private Turma turma() {
        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());
        disciplina.setCodigo("TC-CD");
        disciplina.setNome("Tecnologia de Comunicação de Dados");
        disciplina.setCargaHoraria(80);

        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setCodigo("T01");
        turma.setDisciplina(disciplina);
        return turma;
    }

    private Matricula matricula(Turma turma) {
        Estudante estudante = new Estudante();
        estudante.setId(UUID.randomUUID());
        estudante.setRegistroAcademico("2026000001");

        Matricula matricula = new Matricula();
        matricula.setId(UUID.randomUUID());
        matricula.setTurma(turma);
        matricula.setEstudante(estudante);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setMatriculadaEm(LocalDateTime.of(2026, 3, 1, 8, 0));
        return matricula;
    }

    private Aula aula(Turma turma) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setStatus(AulaStatus.ENCERRADA);
        aula.setDuracaoMinutos(40);
        return aula;
    }

    private Presenca presenca(Matricula matricula, Aula aula, PresencaSituacao situacao) {
        Presenca presenca = new Presenca();
        presenca.setId(UUID.randomUUID());
        presenca.setMatricula(matricula);
        presenca.setAula(aula);
        presenca.setSituacao(situacao);
        presenca.setOrigem(PresencaOrigem.PROFESSOR);
        presenca.setRegistradaEm(LocalDateTime.of(2026, 3, 16, 18, 3));
        return presenca;
    }
}
