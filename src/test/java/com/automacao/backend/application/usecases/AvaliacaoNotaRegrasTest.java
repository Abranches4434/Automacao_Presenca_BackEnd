package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoRequest;
import com.automacao.backend.application.dto.nota.NotaItemRequest;
import com.automacao.backend.application.dto.nota.NotaLoteRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.application.usecases.avaliacao.AddAvaliacaoUseCase;
import com.automacao.backend.application.usecases.avaliacao.DeleteAvaliacaoUseCase;
import com.automacao.backend.application.usecases.avaliacao.UpdateAvaliacaoUseCase;
import com.automacao.backend.application.usecases.nota.LaunchNotasUseCase;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TipoAvaliacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import com.automacao.backend.domain.service.RegrasAvaliacaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regras da F7 (§6.7). Hoje = 10/04/2026. */
@ExtendWith(MockitoExtension.class)
class AvaliacaoNotaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-04-10T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock private TurmaRepository turmaRepository;
    @Mock private AvaliacaoRepository avaliacaoRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private NotaRepository notaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private AuditoriaService auditoriaService;
    @Mock private com.automacao.backend.domain.service.FechamentoTurmaService fechamentoTurmaService;
    @Mock private CurrentUser currentUser;

    private RegrasAvaliacaoService regras;
    private Turma turma;
    private Avaliacao prova;
    private Matricula matricula;

    @BeforeEach
    void setUp() {
        regras = new RegrasAvaliacaoService(avaliacaoRepository);
        Professor professor = new Professor();
        professor.setId(UUID.randomUUID());
        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setProfessor(professor);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);

        prova = new Avaliacao();
        prova.setId(UUID.randomUUID());
        prova.setTurma(turma);
        prova.setNome("P1");
        prova.setPeso(new BigDecimal("40.00"));
        prova.setNotaMaxima(new BigDecimal("10.00"));
        prova.setData(LocalDate.of(2026, 4, 1));

        matricula = new Matricula();
        matricula.setId(UUID.randomUUID());
        matricula.setTurma(turma);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setEstudante(new com.automacao.backend.domain.Estudante());
    }

    // ---------- Avaliação ----------

    @Test
    void rnAva02_somaDosPesosNaoPodePassarDe100() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), null)).thenReturn(new BigDecimal("70.00"));

        assertThrows(BusinessRuleException.class, () -> addAvaliacao().execute(turma.getId(), request("P2", "40")));
        verify(avaliacaoRepository, never()).save(any());
    }

    @Test
    void rnAva03_nomeDuplicadoNaTurmaRetorna409() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.existsByTurmaIdAndNomeIgnoreCase(turma.getId(), "P1")).thenReturn(true);

        assertThrows(DataAlreadyRegistered.class, () -> addAvaliacao().execute(turma.getId(), request(" P1 ", "10")));
    }

    @Test
    void rnAva01_naoCriaAvaliacaoEmTurmaEncerrada() {
        when(currentUser.isAdmin()).thenReturn(true);
        turma.setSituacao(TurmaSituacao.ENCERRADA);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));

        assertThrows(BusinessRuleException.class, () -> addAvaliacao().execute(turma.getId(), request("P2", "10")));
    }

    @Test
    void rnAva04_notaMaximaNaoPodeFicarAbaixoDaMaiorNotaLancada() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), prova.getId())).thenReturn(BigDecimal.ZERO);
        when(notaRepository.existsByAvaliacaoId(prova.getId())).thenReturn(true);
        when(notaRepository.findMaiorValor(prova.getId())).thenReturn(Optional.of(new BigDecimal("9.50")));

        AvaliacaoRequest req = new AvaliacaoRequest("P1", TipoAvaliacao.PROVA, new BigDecimal("40"), new BigDecimal("9"), null, null);

        assertThrows(BusinessRuleException.class, () -> updateAvaliacao().execute(prova.getId(), req));
        assertEquals(new BigDecimal("10.00"), prova.getNotaMaxima());
    }

    @Test
    void rnAva04_alteracaoComNotasEhAuditada() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(avaliacaoRepository.somaPesos(turma.getId(), prova.getId())).thenReturn(BigDecimal.ZERO);
        when(notaRepository.existsByAvaliacaoId(prova.getId())).thenReturn(true);
        when(notaRepository.findMaiorValor(prova.getId())).thenReturn(Optional.of(new BigDecimal("8.00")));

        updateAvaliacao().execute(prova.getId(), request("P1", "50"));

        assertEquals(new BigDecimal("50.00"), prova.getPeso());
        verify(auditoriaService).registrar(eq("Avaliacao"), eq(prova.getId()), eq(AcaoAuditoria.ALTERACAO), any(), any());
    }

    @Test
    void rnAva05_naoExcluiAvaliacaoComNotas() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));
        when(notaRepository.existsByAvaliacaoId(prova.getId())).thenReturn(true);

        var useCase = new DeleteAvaliacaoUseCase(avaliacaoRepository, notaRepository, regras, new TurmaAccessPolicy(currentUser));

        assertThrows(BusinessRuleException.class, () -> useCase.execute(prova.getId()));
        verify(avaliacaoRepository, never()).delete(any());
    }

    // ---------- Nota ----------

    @Test
    void rnNot01_notaAcimaDaMaximaEhRejeitada() {
        stubLancamento();

        assertThrows(InvalidDataException.class, () -> launch().execute(prova.getId(), lote("10.01")));
        verify(notaRepository, never()).save(any());
    }

    @Test
    void rnNot06_lancamentoCriaNotaComDuasCasasEAudita() {
        stubLancamento();

        var resp = launch().execute(prova.getId(), lote("7.555"));

        assertEquals(new BigDecimal("7.56"), resp.get(0).valor());
        verify(auditoriaService).registrar(eq("Nota"), any(), eq(AcaoAuditoria.CRIACAO), any(), any());
    }

    @Test
    void rnNot04_relancarOMesmoValorNaoAlteraNemAudita() {
        stubLancamento();
        Nota existente = new Nota();
        existente.setMatricula(matricula);
        existente.setAvaliacao(prova);
        existente.setValor(new BigDecimal("7.00"));
        when(notaRepository.findByAvaliacaoId(prova.getId())).thenReturn(List.of(existente));

        launch().execute(prova.getId(), lote("7"));

        verify(notaRepository, never()).save(any());
        verify(auditoriaService, never()).registrar(any(), any(), any(), any(), any());
    }

    @Test
    void rnNot02_matriculaNaoAtivaNaoRecebeNota() {
        stubLancamento();
        matricula.setSituacao(MatriculaSituacao.TRANCADA);

        assertThrows(InvalidDataException.class, () -> launch().execute(prova.getId(), lote("8")));
    }

    @Test
    void rnNot05_avaliacaoComDataFuturaNaoRecebeNota() {
        when(currentUser.isAdmin()).thenReturn(true);
        prova.setData(LocalDate.of(2026, 5, 1));
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));

        assertThrows(BusinessRuleException.class, () -> launch().execute(prova.getId(), lote("8")));
    }

    @Test
    void rnNot03_professorNaoLancaNotaEmTurmaEncerrada() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(turma.getProfessor().getId()));
        turma.setSituacao(TurmaSituacao.ENCERRADA);
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));

        assertThrows(BusinessRuleException.class, () -> launch().execute(prova.getId(), lote("8")));
    }

    // ---------- helpers ----------

    private void stubLancamento() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(avaliacaoRepository.findById(prova.getId())).thenReturn(Optional.of(prova));
        when(matriculaRepository.findAllById(any())).thenReturn(List.of(matricula));
    }

    private AvaliacaoRequest request(String nome, String peso) {
        return new AvaliacaoRequest(nome, TipoAvaliacao.PROVA, new BigDecimal(peso), null, null, null);
    }

    private NotaLoteRequest lote(String valor) {
        return new NotaLoteRequest(List.of(new NotaItemRequest(matricula.getId(), new BigDecimal(valor))));
    }

    private AddAvaliacaoUseCase addAvaliacao() {
        return new AddAvaliacaoUseCase(turmaRepository, avaliacaoRepository, matriculaRepository, regras,
            new TurmaAccessPolicy(currentUser), new AcademicoProperties());
    }

    private UpdateAvaliacaoUseCase updateAvaliacao() {
        return new UpdateAvaliacaoUseCase(avaliacaoRepository, turmaRepository, notaRepository, regras,
            new TurmaAccessPolicy(currentUser), auditoriaService, new AcademicoProperties());
    }

    private LaunchNotasUseCase launch() {
        return new LaunchNotasUseCase(avaliacaoRepository, matriculaRepository, notaRepository, usuarioRepository, regras,
            new TurmaAccessPolicy(currentUser), auditoriaService, currentUser, CLOCK, fechamentoTurmaService);
    }
}
