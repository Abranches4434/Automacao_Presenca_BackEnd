package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.fechamento.EncerrarTurmaRequest;
import com.automacao.backend.application.dto.fechamento.FechamentoTurmaResponse;
import com.automacao.backend.application.dto.fechamento.ReabrirTurmaRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.application.usecases.turma.CloseTurmaUseCase;
import com.automacao.backend.application.usecases.turma.ReopenTurmaUseCase;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.ChamadaService;
import com.automacao.backend.domain.service.FechamentoTurmaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Fechamento da turma (§6.8) e resultado final (§5.14). Hoje = 10/07/2026. Disciplina de 2h (120 min). */
@ExtendWith(MockitoExtension.class)
class FechamentoTurmaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-10T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate HOJE = LocalDate.of(2026, 7, 10);

    @Mock private TurmaRepository turmaRepository;
    @Mock private AvaliacaoRepository avaliacaoRepository;
    @Mock private AulaRepository aulaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private NotaRepository notaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private ChamadaService chamadaService;
    @Mock private AuditoriaService auditoriaService;
    @Mock private CurrentUser currentUser;

    private final AcademicoProperties props = new AcademicoProperties();
    private final CalculoAcademicoService calculo = new CalculoAcademicoService(props);
    private Turma turma;

    @BeforeEach
    void setUp() {
        Disciplina disciplina = new Disciplina();
        disciplina.setCargaHoraria(2);
        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setSituacao(PeriodoSituacao.EM_ANDAMENTO);
        Professor professor = new Professor();
        professor.setId(UUID.randomUUID());
        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setDisciplina(disciplina);
        turma.setPeriodoLetivo(periodo);
        turma.setProfessor(professor);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
    }

    @Test
    void resultado_faltaPrevaleceSobreNota() {
        assertEquals(MatriculaSituacao.REPROVADO_FALTA, calculo.resultado(new BigDecimal("9.00"), new BigDecimal("74.99")));
        assertEquals(MatriculaSituacao.REPROVADO_NOTA, calculo.resultado(new BigDecimal("5.99"), new BigDecimal("75.00")));
        assertEquals(MatriculaSituacao.APROVADO, calculo.resultado(new BigDecimal("6.00"), new BigDecimal("75.00")));
    }

    @Test
    void encerrarExigeSomaDePesosIgualA100() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), null)).thenReturn(new BigDecimal("90.00"));

        assertThrows(BusinessRuleException.class, () -> close().execute(turma.getId(), null));
        assertEquals(TurmaSituacao.EM_ANDAMENTO, turma.getSituacao());
    }

    @Test
    void aulasPendentesBloqueiamOEncerramentoEForcarESoDoAdmin() {
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), null)).thenReturn(new BigDecimal("100.00"));
        when(aulaRepository.findByTurmaIdAndStatusInAndDataLessThanEqual(eq(turma.getId()), any(), eq(HOJE)))
            .thenReturn(List.of(new Aula()));

        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(turma.getProfessor().getId()));
        assertThrows(BusinessRuleException.class, () -> close().execute(turma.getId(), null));
        assertThrows(ForbiddenOperationException.class, () -> close().execute(turma.getId(), new EncerrarTurmaRequest(true)));
    }

    @Test
    void encerrarCalculaResultadosTravaATurmaEAudita() {
        Avaliacao p1 = avaliacao("60"), p2 = avaliacao("40");
        Matricula aprovado = matricula("Ana"), reprovadoNota = matricula("Bia"), reprovadoFalta = matricula("Caio");
        Aula a1 = aula(60), a2 = aula(60);

        List<Nota> notas = new ArrayList<>();
        notas.addAll(List.of(nota(aprovado, p1, "8"), nota(aprovado, p2, "7")));     // 4,8 + 2,8 = 7,6
        notas.addAll(List.of(nota(reprovadoNota, p1, "5"), nota(reprovadoNota, p2, "6"))); // 3,0 + 2,4 = 5,4
        notas.addAll(List.of(nota(reprovadoFalta, p1, "10"), nota(reprovadoFalta, p2, "10")));
        List<Presenca> presencas = List.of(
            presenca(aprovado, a1, PresencaSituacao.PRESENTE), presenca(aprovado, a2, PresencaSituacao.PRESENTE),
            presenca(reprovadoNota, a1, PresencaSituacao.PRESENTE), presenca(reprovadoNota, a2, PresencaSituacao.PRESENTE),
            presenca(reprovadoFalta, a1, PresencaSituacao.AUSENTE), presenca(reprovadoFalta, a2, PresencaSituacao.PRESENTE)); // 50%

        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), null)).thenReturn(new BigDecimal("100.00"));
        when(avaliacaoRepository.findByTurmaIdOrdenadas(turma.getId())).thenReturn(List.of(p1, p2));
        when(notaRepository.findByAvaliacaoTurmaId(turma.getId())).thenReturn(notas);
        when(presencaRepository.findByAulaTurmaId(turma.getId())).thenReturn(presencas);
        when(matriculaRepository.findByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA))
            .thenReturn(List.of(aprovado, reprovadoNota, reprovadoFalta));

        FechamentoTurmaResponse resp = close().execute(turma.getId(), null);

        assertEquals(TurmaSituacao.ENCERRADA, turma.getSituacao());
        assertEquals(1, resp.aprovados());
        assertEquals(1, resp.reprovadosNota());
        assertEquals(1, resp.reprovadosFalta());
        assertEquals(new BigDecimal("7.60"), aprovado.getMediaFinal());
        assertEquals(new BigDecimal("100.00"), aprovado.getFrequenciaFinal());
        assertEquals(new BigDecimal("50.00"), reprovadoFalta.getFrequenciaFinal());
        assertEquals(MatriculaSituacao.REPROVADO_FALTA, reprovadoFalta.getSituacao());
        verify(auditoriaService).registrar(eq("Turma"), eq(turma.getId()), eq(AcaoAuditoria.ENCERRAMENTO), any(), any());
    }

    @Test
    void reabrirVoltaParaEmAndamentoEZeraResultados() {
        turma.setSituacao(TurmaSituacao.ENCERRADA);
        Matricula m = matricula("Ana");
        m.setSituacao(MatriculaSituacao.APROVADO);
        m.setMediaFinal(new BigDecimal("8.00"));
        m.setFrequenciaFinal(new BigDecimal("90.00"));
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(matriculaRepository.findByTurmaIdAndSituacaoIn(eq(turma.getId()), any())).thenReturn(List.of(m));

        new ReopenTurmaUseCase(turmaRepository, matriculaRepository, auditoriaService)
            .execute(turma.getId(), new ReabrirTurmaRequest("Erro na nota da P2"));

        assertEquals(TurmaSituacao.EM_ANDAMENTO, turma.getSituacao());
        assertEquals(MatriculaSituacao.ATIVA, m.getSituacao());
        assertNull(m.getMediaFinal());
        verify(auditoriaService).registrar(eq("Turma"), eq(turma.getId()), eq(AcaoAuditoria.REABERTURA), any(), any());
    }

    @Test
    void recalculoSoOcorreEmTurmaEncerrada() {
        Matricula m = matricula("Ana");
        new FechamentoTurmaService(matriculaRepository, avaliacaoRepository, notaRepository, presencaRepository, calculo)
            .recalcularSeEncerrada(m);

        verify(matriculaRepository, org.mockito.Mockito.never()).save(any());
    }

    // ---------- helpers ----------

    private CloseTurmaUseCase close() {
        FechamentoTurmaService fechamento = new FechamentoTurmaService(
            matriculaRepository, avaliacaoRepository, notaRepository, presencaRepository, calculo);
        return new CloseTurmaUseCase(turmaRepository, avaliacaoRepository, aulaRepository, chamadaService, fechamento,
            new TurmaAccessPolicy(currentUser), auditoriaService, currentUser, CLOCK);
    }

    private Avaliacao avaliacao(String peso) {
        Avaliacao a = new Avaliacao();
        a.setId(UUID.randomUUID());
        a.setPeso(new BigDecimal(peso));
        a.setNotaMaxima(new BigDecimal("10"));
        return a;
    }

    private Matricula matricula(String nome) {
        com.automacao.backend.domain.Usuario u = new com.automacao.backend.domain.Usuario();
        u.setNome(nome);
        Estudante e = new Estudante();
        e.setUsuario(u);
        Matricula m = new Matricula();
        m.setId(UUID.randomUUID());
        m.setTurma(turma);
        m.setEstudante(e);
        m.setSituacao(MatriculaSituacao.ATIVA);
        return m;
    }

    private Aula aula(int minutos) {
        Aula a = new Aula();
        a.setId(UUID.randomUUID());
        a.definirHorario(LocalTime.of(8, 0), LocalTime.of(8, 0).plusMinutes(minutos));
        a.setStatus(AulaStatus.ENCERRADA);
        return a;
    }

    private Nota nota(Matricula m, Avaliacao a, String valor) {
        Nota n = new Nota();
        n.setMatricula(m);
        n.setAvaliacao(a);
        n.setValor(new BigDecimal(valor));
        return n;
    }

    private Presenca presenca(Matricula m, Aula a, PresencaSituacao situacao) {
        Presenca p = new Presenca();
        p.setMatricula(m);
        p.setAula(a);
        p.setSituacao(situacao);
        return p;
    }
}
