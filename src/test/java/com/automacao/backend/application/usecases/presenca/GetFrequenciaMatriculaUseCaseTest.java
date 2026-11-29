package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.infrastructure.security.policy.MatriculaAccessPolicy;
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
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetFrequenciaMatriculaUseCaseTest {

    @Mock private MatriculaRepository matriculaRepository;
    @Mock private AulaRepository aulaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private CalculoAcademicoService calculoAcademicoService;
    @Mock private MatriculaAccessPolicy matriculaAccessPolicy;

    @Test
    void deveDevolverRegistradaEmMesmoParaFaltaDoSistema() {
        LocalDateTime registradaEm = LocalDateTime.of(2026, 3, 16, 18, 3, 12);
        Matricula matricula = matricula();
        Aula aula = aula(matricula, LocalDate.of(2026, 3, 16));
        Presenca presenca = presenca(matricula, aula, registradaEm, PresencaSituacao.AUSENTE, PresencaOrigem.SISTEMA);

        mocka(matricula, List.of(aula), List.of(presenca));

        var resposta = useCase().execute(matricula.getId());

        assertEquals(registradaEm, resposta.aulas().get(0).registradaEm());
        assertEquals(PresencaOrigem.SISTEMA, resposta.aulas().get(0).origem());
    }

    @Test
    void deveContarSomenteAulasPresentesNoResumo() {
        Matricula matricula = matricula();
        Aula a1 = aula(matricula, LocalDate.of(2026, 3, 16));
        Aula a2 = aula(matricula, LocalDate.of(2026, 3, 17));
        Aula a3 = aula(matricula, LocalDate.of(2026, 3, 18));
        Presenca p1 = presenca(matricula, a1, LocalDateTime.of(2026, 3, 16, 18, 3),
            PresencaSituacao.PRESENTE, PresencaOrigem.BLE);
        Presenca p2 = presenca(matricula, a2, LocalDateTime.of(2026, 3, 17, 18, 3),
            PresencaSituacao.JUSTIFICADA, PresencaOrigem.PROFESSOR);
        Presenca p3 = presenca(matricula, a3, LocalDateTime.of(2026, 3, 18, 18, 3),
            PresencaSituacao.AUSENTE, PresencaOrigem.SISTEMA);

        mocka(matricula, List.of(a1, a2, a3), List.of(p1, p2, p3));

        var resposta = useCase().execute(matricula.getId());

        assertEquals(3, resposta.resumo().totalAulas());
        assertEquals(1, resposta.resumo().aulasPresentes());
    }

    @Test
    void deveDevolverRegistradaEmNuloQuandoNaoHaRegistro() {
        Matricula matricula = matricula();
        Aula aula = aula(matricula, LocalDate.of(2026, 3, 17));

        mocka(matricula, List.of(aula), List.of());

        var resposta = useCase().execute(matricula.getId());

        assertNull(resposta.aulas().get(0).registradaEm());
        assertNull(resposta.aulas().get(0).situacao());
    }

    private GetFrequenciaMatriculaUseCase useCase() {
        return new GetFrequenciaMatriculaUseCase(
            matriculaRepository,
            aulaRepository,
            presencaRepository,
            calculoAcademicoService,
            matriculaAccessPolicy
        );
    }

    private void mocka(Matricula matricula, List<Aula> aulas, List<Presenca> presencas) {
        when(matriculaRepository.findById(matricula.getId())).thenReturn(Optional.of(matricula));
        when(presencaRepository.findByMatriculaId(matricula.getId())).thenReturn(presencas);
        when(aulaRepository.findByTurmaIdOrderByDataAscHoraInicioAsc(matricula.getTurma().getId()))
            .thenReturn(aulas);
        when(calculoAcademicoService.calcularFrequencia(any(), anyInt())).thenReturn(new FrequenciaCalculada(
            0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, false));
    }

    private Matricula matricula() {
        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());
        disciplina.setNome("Tecnologia de Comunicação de Dados");
        disciplina.setCargaHoraria(80);

        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setCodigo("T01");
        turma.setDisciplina(disciplina);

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

    private Aula aula(Matricula matricula, LocalDate data) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(matricula.getTurma());
        aula.setData(data);
        aula.setHoraInicio(LocalTime.of(18, 0));
        aula.setHoraFim(LocalTime.of(18, 40));
        aula.setDuracaoMinutos(40);
        aula.setStatus(AulaStatus.ENCERRADA);
        return aula;
    }

    private Presenca presenca(
        Matricula matricula,
        Aula aula,
        LocalDateTime registradaEm,
        PresencaSituacao situacao,
        PresencaOrigem origem
    ) {
        Presenca presenca = new Presenca();
        presenca.setId(UUID.randomUUID());
        presenca.setMatricula(matricula);
        presenca.setAula(aula);
        presenca.setSituacao(situacao);
        presenca.setOrigem(origem);
        presenca.setRegistradaEm(registradaEm);
        return presenca;
    }
}
