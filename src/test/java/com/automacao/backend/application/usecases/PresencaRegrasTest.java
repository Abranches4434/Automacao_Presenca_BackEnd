package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.aula.AbrirChamadaResponse;
import com.automacao.backend.application.dto.aula.CheckinRequest;
import com.automacao.backend.application.dto.presenca.PresencaItemRequest;
import com.automacao.backend.application.dto.presenca.PresencaLoteRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.TooManyRequestsException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.application.usecases.aula.CheckinUseCase;
import com.automacao.backend.application.usecases.aula.OpenChamadaUseCase;
import com.automacao.backend.application.usecases.presenca.LaunchPresencasUseCase;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import com.automacao.backend.domain.service.ChamadaService;
import com.automacao.backend.domain.service.RegrasPresencaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regras da F6 (§6.6). Hoje = 16/03/2026 (segunda), 18:05. */
@ExtendWith(MockitoExtension.class)
class PresencaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-16T21:05:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate HOJE = LocalDate.of(2026, 3, 16);

    @Mock private AulaRepository aulaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CurrentUser currentUser;
    @Mock private RateLimitService rateLimitService;
    @Mock private AuditoriaService auditoriaService;
    @Mock private com.automacao.backend.domain.service.FechamentoTurmaService fechamentoTurmaService;

    private final AcademicoProperties props = new AcademicoProperties();
    private Turma turma;
    private Aula aula;
    private Matricula matricula;
    private UUID estudanteId;

    @BeforeEach
    void setUp() {
        Professor professor = new Professor();
        professor.setId(UUID.randomUUID());
        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setProfessor(professor);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);

        aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setData(HOJE);
        aula.definirHorario(LocalTime.parse("18:00"), LocalTime.parse("18:40"));
        aula.setStatus(AulaStatus.AGENDADA);

        estudanteId = UUID.randomUUID();
        com.automacao.backend.domain.Estudante estudante = new com.automacao.backend.domain.Estudante();
        estudante.setId(estudanteId);
        matricula = new Matricula();
        matricula.setId(UUID.randomUUID());
        matricula.setTurma(turma);
        matricula.setEstudante(estudante);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setMatriculadaEm(LocalDateTime.of(2026, 3, 2, 9, 0));
    }

    // ---------- Abrir chamada ----------

    @Test
    void rnPre02_abrirChamadaGeraCodigoEExpiracao() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));

        AbrirChamadaResponse resp = openChamada().execute(aula.getId(), null);

        assertEquals(6, resp.codigo().length());
        assertEquals(LocalDateTime.of(2026, 3, 16, 18, 15), resp.expiraEm()); // 18:05 + 10 min
        assertEquals(AulaStatus.CHAMADA_ABERTA, aula.getStatus());
    }

    @Test
    void d09_chamadaOnlineSoNoDiaDaAulaEJanelaAteADuracao() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));

        assertThrows(BusinessRuleException.class,
            () -> openChamada().execute(aula.getId(), new com.automacao.backend.application.dto.aula.AbrirChamadaRequest(41)));

        aula.setData(HOJE.minusDays(2));
        assertThrows(BusinessRuleException.class, () -> openChamada().execute(aula.getId(), null));
    }

    @Test
    void rnAul08_naoAbreChamadaDeAulaCancelada() {
        when(currentUser.isAdmin()).thenReturn(true);
        aula.cancelar("Greve");
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));

        assertThrows(BusinessRuleException.class, () -> openChamada().execute(aula.getId(), null));
    }

    // ---------- Check-in ----------

    @Test
    void rnPre03_checkinValidoRegistraPresente() {
        abrirChamadaComCodigo("ABC234");
        stubCheckinBase();

        checkin().execute(aula.getId(), new CheckinRequest(" abc234 "));

        ArgumentCaptor<Presenca> captor = ArgumentCaptor.forClass(Presenca.class);
        verify(presencaRepository).save(captor.capture());
        assertEquals(PresencaSituacao.PRESENTE, captor.getValue().getSituacao());
        assertEquals(PresencaOrigem.CHECKIN, captor.getValue().getOrigem());
    }

    @Test
    void rnPre03_checkinComCodigoErradoOuExpiradoEhRecusado() {
        abrirChamadaComCodigo("ABC234");
        stubCheckinBase();

        assertThrows(BusinessRuleException.class, () -> checkin().execute(aula.getId(), new CheckinRequest("ZZZ999")));

        aula.setChamadaExpiraEm(LocalDateTime.of(2026, 3, 16, 18, 0));
        assertThrows(BusinessRuleException.class, () -> checkin().execute(aula.getId(), new CheckinRequest("ABC234")));
        verify(presencaRepository, never()).save(any());
    }

    @Test
    void rnPre03_checkinEhIdempotente() {
        abrirChamadaComCodigo("ABC234");
        stubCheckinBase();
        Presenca jaPresente = new Presenca();
        jaPresente.setSituacao(PresencaSituacao.PRESENTE);
        when(presencaRepository.findByAulaIdAndMatriculaId(aula.getId(), matricula.getId())).thenReturn(Optional.of(jaPresente));

        checkin().execute(aula.getId(), new CheckinRequest("ABC234"));

        verify(presencaRepository, never()).save(any());
    }

    @Test
    void checkinSemMatriculaAtivaNaTurmaEhProibido() {
        abrirChamadaComCodigo("ABC234");
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(currentUser.estudanteId()).thenReturn(Optional.of(estudanteId));
        when(aulaRepository.findById(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findForUpdateByEstudanteAndTurma(estudanteId, turma.getId(), MatriculaSituacao.ATIVA))
            .thenReturn(Optional.empty());

        assertThrows(ForbiddenOperationException.class, () -> checkin().execute(aula.getId(), new CheckinRequest("ABC234")));
    }

    @Test
    void rnPre04_excessoDeTentativasRetorna429EAudita() {
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(currentUser.estudanteId()).thenReturn(Optional.of(estudanteId));
        doThrow(new TooManyRequestsException("Muitas tentativas"))
            .when(rateLimitService).checkAndConsume(anyString(), anyInt(), anyLong());

        assertThrows(TooManyRequestsException.class, () -> checkin().execute(aula.getId(), new CheckinRequest("ABC234")));
        verify(auditoriaService).registrarIndependente(eq("Aula"), eq(aula.getId()), eq(AcaoAuditoria.BLOQUEIO), any(), any());
    }

    // ---------- Encerramento ----------

    @Test
    void rnPre06_encerrarRegistraFaltaAutomaticaRespeitandoMatriculaTardia() {
        Matricula tardia = new Matricula();
        tardia.setId(UUID.randomUUID());
        tardia.setTurma(turma);
        tardia.setSituacao(MatriculaSituacao.ATIVA);
        tardia.setMatriculadaEm(LocalDateTime.of(2026, 3, 17, 8, 0)); // depois da aula

        Matricula jaPresente = new Matricula();
        jaPresente.setId(UUID.randomUUID());
        Presenca presente = new Presenca();
        presente.setMatricula(jaPresente);

        when(presencaRepository.findByAulaId(aula.getId())).thenReturn(List.of(presente));
        when(matriculaRepository.findByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA))
            .thenReturn(List.of(matricula, tardia, jaPresente));

        int faltas = chamadaService().encerrar(aula);

        assertEquals(1, faltas, "Só a matrícula regular sem presença ganha falta");
        assertEquals(AulaStatus.ENCERRADA, aula.getStatus());
        assertNull(aula.getCodigoChamada());
    }

    @Test
    void rnPre06_jobEncerraChamadaExpiradaEAudita() {
        abrirChamadaComCodigo("ABC234");
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA)).thenReturn(List.of(matricula));

        chamadaService().encerrarExpirada(aula.getId());

        assertEquals(AulaStatus.ENCERRADA, aula.getStatus());
        verify(presencaRepository).saveAll(org.mockito.ArgumentMatchers.argThat(faltas ->
            faltas.iterator().next().getOrigem() == PresencaOrigem.SISTEMA));
        verify(auditoriaService).registrar(eq("Aula"), eq(aula.getId()), eq(AcaoAuditoria.ENCERRAMENTO), any(), any());
    }

    @Test
    void jobIgnoraAulaQueJaFoiEncerradaManualmente() {
        aula.setStatus(AulaStatus.ENCERRADA);
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));

        chamadaService().encerrarExpirada(aula.getId());

        verify(presencaRepository, never()).saveAll(any());
    }

    // ---------- Lançamento manual ----------

    @Test
    void rnPre07_lancamentoManualCriaEAudita() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(turma.getProfessor().getId()));
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findAllById(any())).thenReturn(List.of(matricula));

        var resp = launch().execute(aula.getId(), lote(PresencaSituacao.PRESENTE, null));

        assertEquals(1, resp.size());
        assertEquals(PresencaOrigem.PROFESSOR, resp.get(0).origem());
        verify(auditoriaService).registrar(eq("Presenca"), any(), eq(AcaoAuditoria.CRIACAO), any(), any());
    }

    @Test
    void rnPre09_justificarExigeTextoEAusenciaPrevia() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findAllById(any())).thenReturn(List.of(matricula));

        assertThrows(InvalidDataException.class, () -> launch().execute(aula.getId(), lote(PresencaSituacao.JUSTIFICADA, " ")));
        assertThrows(BusinessRuleException.class, () -> launch().execute(aula.getId(), lote(PresencaSituacao.JUSTIFICADA, "Atestado")));
    }

    @Test
    void rnPre08_matriculaDeOutraTurmaEhRejeitada() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        Turma outra = new Turma();
        outra.setId(UUID.randomUUID());
        matricula.setTurma(outra);
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findAllById(any())).thenReturn(List.of(matricula));

        assertThrows(InvalidDataException.class, () -> launch().execute(aula.getId(), lote(PresencaSituacao.PRESENTE, null)));
    }

    @Test
    void rnPre07_professorNaoAlteraPresencaDeTurmaEncerrada() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(turma.getProfessor().getId()));
        turma.setSituacao(TurmaSituacao.ENCERRADA);
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));

        assertThrows(BusinessRuleException.class, () -> launch().execute(aula.getId(), lote(PresencaSituacao.PRESENTE, null)));
    }

    // ---------- helpers ----------

    private void abrirChamadaComCodigo(String codigo) {
        aula.setStatus(AulaStatus.CHAMADA_ABERTA);
        aula.setCodigoChamada(codigo);
        aula.setChamadaExpiraEm(LocalDateTime.of(2026, 3, 16, 18, 15));
    }

    private void stubCheckinBase() {
        when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        when(currentUser.estudanteId()).thenReturn(Optional.of(estudanteId));
        when(aulaRepository.findById(aula.getId())).thenReturn(Optional.of(aula));
        when(matriculaRepository.findForUpdateByEstudanteAndTurma(estudanteId, turma.getId(), MatriculaSituacao.ATIVA))
            .thenReturn(Optional.of(matricula));
    }

    private PresencaLoteRequest lote(PresencaSituacao situacao, String justificativa) {
        return new PresencaLoteRequest(List.of(new PresencaItemRequest(matricula.getId(), situacao, justificativa)));
    }

    private ChamadaService chamadaService() {
        return new ChamadaService(aulaRepository, matriculaRepository, presencaRepository, auditoriaService, props, CLOCK);
    }

    private OpenChamadaUseCase openChamada() {
        return new OpenChamadaUseCase(aulaRepository, chamadaService(), new TurmaAccessPolicy(currentUser), props, CLOCK);
    }

    private CheckinUseCase checkin() {
        return new CheckinUseCase(aulaRepository, matriculaRepository, presencaRepository, usuarioRepository,
            currentUser, rateLimitService, auditoriaService, props, CLOCK);
    }

    private LaunchPresencasUseCase launch() {
        return new LaunchPresencasUseCase(aulaRepository, matriculaRepository, presencaRepository, usuarioRepository,
            new RegrasPresencaService(), new TurmaAccessPolicy(currentUser), auditoriaService, currentUser, CLOCK, fechamentoTurmaService);
    }
}
