package com.automacao.backend.application.usecases.ble;

import com.automacao.backend.application.dto.ble.DeteccaoBleRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleResponse;
import com.automacao.backend.application.dto.ble.ResultadoDeteccaoBle;
import com.automacao.backend.application.dto.ble.TokenBleResponse;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenBleHashService;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.TokenBeacon;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.TokenBeaconRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BlePresencaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-16T21:05:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate HOJE = LocalDate.of(2026, 3, 16);
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 3, 16, 18, 5);

    @Mock private AulaRepository aulaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private TokenBeaconRepository tokenBeaconRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private EstudanteRepository estudanteRepository;
    @Mock private CurrentUser currentUser;
    @Mock private RateLimitService rateLimitService;
    @Mock private AuditoriaService auditoriaService;

    private final AcademicoProperties properties = new AcademicoProperties();
    private final TokenBleHashService hashService = new TokenBleHashService();
    private TurmaAccessPolicy turmaAccessPolicy;
    private Aula aula;
    private Matricula matricula;
    private UUID identificador;
    private TokenBeacon token;

    @BeforeEach
    void setUp() {
        turmaAccessPolicy = new TurmaAccessPolicy(currentUser);

        Professor professor = new Professor();
        professor.setId(UUID.randomUUID());
        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setProfessor(professor);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);

        aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setData(HOJE);
        aula.definirHorario(LocalTime.parse("18:00"), LocalTime.parse("18:40"));
        aula.setStatus(AulaStatus.CHAMADA_ABERTA);
        aula.setChamadaExpiraEm(LocalDateTime.of(2026, 3, 16, 18, 15));

        Usuario usuario = new Usuario();
        usuario.setNome("Ana Silva");
        Estudante estudante = new Estudante();
        estudante.setId(UUID.randomUUID());
        estudante.setUsuario(usuario);
        matricula = new Matricula();
        matricula.setId(UUID.randomUUID());
        matricula.setTurma(turma);
        matricula.setEstudante(estudante);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setMatriculadaEm(LocalDateTime.of(2026, 3, 2, 9, 0));

        identificador = UUID.randomUUID();
        token = new TokenBeacon();
        token.setId(UUID.randomUUID());
        token.setTokenHash(hashService.hash(identificador));
        token.setEstudante(estudante);
        token.setCriadoEm(AGORA.minusMinutes(1));
        token.setExpiraEm(AGORA.plusMinutes(9));
    }

    @Test
    void emiteIdentificadorComHashSemDadoSensivelEExpiracaoConfigurada() {
        when(currentUser.estudanteId()).thenReturn(Optional.of(matricula.getEstudante().getId()));
        when(estudanteRepository.getReferenceById(matricula.getEstudante().getId()))
            .thenReturn(matricula.getEstudante());

        TokenBleResponse resposta = emissor().execute();

        assertEquals(properties.getBle().getValidadeTokenMinutos(),
            java.time.Duration.between(AGORA, resposta.expiraEm()).toMinutes());
        ArgumentCaptor<TokenBeacon> captor = ArgumentCaptor.forClass(TokenBeacon.class);
        verify(tokenBeaconRepository).save(captor.capture());
        assertNotEquals(resposta.identificador().toString(), captor.getValue().getTokenHash());
        assertEquals(hashService.hash(resposta.identificador()), captor.getValue().getTokenHash());
        verify(tokenBeaconRepository).deleteByEstudanteIdAndExpiraEmBefore(
            matricula.getEstudante().getId(), AGORA);
    }

    @Test
    void detectaIdentificadorValidoRegistraPresencaComOrigemBleEConsomeToken() {
        stubAula();
        when(tokenBeaconRepository.findByTokenHash(hashService.hash(identificador))).thenReturn(Optional.of(token));
        when(matriculaRepository.findForUpdateByEstudanteAndTurma(
            matricula.getEstudante().getId(), aula.getTurma().getId(), MatriculaSituacao.ATIVA))
            .thenReturn(Optional.of(matricula));
        when(presencaRepository.findByAulaIdAndMatriculaId(aula.getId(), matricula.getId()))
            .thenReturn(Optional.empty());

        DetectarPresencasBleResponse resposta = detector().execute(aula.getId(), request(identificador));

        assertEquals(ResultadoDeteccaoBle.REGISTRADA, resposta.resultados().get(0).status());
        ArgumentCaptor<Presenca> captor = ArgumentCaptor.forClass(Presenca.class);
        verify(presencaRepository).save(captor.capture());
        assertEquals(PresencaSituacao.PRESENTE, captor.getValue().getSituacao());
        assertEquals(PresencaOrigem.BLE, captor.getValue().getOrigem());
        verify(tokenBeaconRepository).save(token);
        assertEquals(aula.getId(), token.getAula().getId());
        assertEquals(AGORA, token.getConsumidoEm());
    }

    @Test
    void identificadorConsumidoNaoRegistraNovaPresenca() {
        stubAula();
        token.consumir(aula, AGORA.minusMinutes(1));
        when(tokenBeaconRepository.findByTokenHash(hashService.hash(identificador))).thenReturn(Optional.of(token));

        DetectarPresencasBleResponse resposta = detector().execute(aula.getId(), request(identificador));

        assertEquals(ResultadoDeteccaoBle.TOKEN_JA_USADO, resposta.resultados().get(0).status());
        verify(presencaRepository, never()).save(any());
    }

    @Test
    void identificadorExpiradoNaoRegistraPresenca() {
        stubAula();
        token.setExpiraEm(AGORA.minusSeconds(1));
        when(tokenBeaconRepository.findByTokenHash(hashService.hash(identificador))).thenReturn(Optional.of(token));

        DetectarPresencasBleResponse resposta = detector().execute(aula.getId(), request(identificador));

        assertEquals(ResultadoDeteccaoBle.TOKEN_EXPIRADO, resposta.resultados().get(0).status());
        verify(presencaRepository, never()).save(any());
    }

    @Test
    void estudanteSemMatriculaAtivaNaTurmaNaoRegistraPresenca() {
        stubAula();
        when(tokenBeaconRepository.findByTokenHash(hashService.hash(identificador))).thenReturn(Optional.of(token));
        when(matriculaRepository.findForUpdateByEstudanteAndTurma(
            matricula.getEstudante().getId(), aula.getTurma().getId(), MatriculaSituacao.ATIVA))
            .thenReturn(Optional.empty());

        DetectarPresencasBleResponse resposta = detector().execute(aula.getId(), request(identificador));

        assertEquals(ResultadoDeteccaoBle.ALUNO_NAO_MATRICULADO, resposta.resultados().get(0).status());
        verify(presencaRepository, never()).save(any());
    }

    @Test
    void identificadorRepetidoNoLoteEhMarcadoSemConsumirToken() {
        stubAula();
        when(tokenBeaconRepository.findByTokenHash(hashService.hash(identificador))).thenReturn(Optional.of(token));
        when(matriculaRepository.findForUpdateByEstudanteAndTurma(
            matricula.getEstudante().getId(), aula.getTurma().getId(), MatriculaSituacao.ATIVA))
            .thenReturn(Optional.of(matricula));
        when(presencaRepository.findByAulaIdAndMatriculaId(aula.getId(), matricula.getId()))
            .thenReturn(Optional.empty());

        DetectarPresencasBleResponse resposta = detector().execute(aula.getId(),
            new DetectarPresencasBleRequest(aula.getId(),
                List.of(new DeteccaoBleRequest(identificador, -60), new DeteccaoBleRequest(identificador, -70))));

        assertEquals(2, resposta.resultados().size());
        assertEquals(ResultadoDeteccaoBle.REGISTRADA, resposta.resultados().get(0).status());
        assertEquals(ResultadoDeteccaoBle.IDENTIFICADOR_REPETIDO, resposta.resultados().get(1).status());
        verify(tokenBeaconRepository, org.mockito.Mockito.times(1)).save(token);
    }

    @Test
    void chamadaFechadaBloqueiaDeteccaoAntesDeConsultarTokens() {
        aula.setStatus(AulaStatus.AGENDADA);
        stubAula();

        assertThrows(BusinessRuleException.class, () -> detector().execute(aula.getId(), request(identificador)));
        verify(tokenBeaconRepository, never()).findByTokenHash(any());
    }

    @Test
    void aulaDaUrlDifferenteDoCorpoEhRecusada() {
        assertThrows(BusinessRuleException.class, () -> detector().execute(aula.getId(),
            new DetectarPresencasBleRequest(UUID.randomUUID(), List.of(new DeteccaoBleRequest(identificador, -60)))));
    }

    private DetectarPresencasBleRequest request(UUID id) {
        return new DetectarPresencasBleRequest(aula.getId(), List.of(new DeteccaoBleRequest(id, -60)));
    }

    private void stubAula() {
        lenient().when(currentUser.isAdmin()).thenReturn(true);
        lenient().when(currentUser.usuarioId()).thenReturn(UUID.randomUUID());
        lenient().when(usuarioRepository.getReferenceById(any())).thenReturn(new Usuario());
        when(aulaRepository.findByIdForUpdate(aula.getId())).thenReturn(Optional.of(aula));
    }

    private EmitirTokenBleUseCase emissor() {
        return new EmitirTokenBleUseCase(tokenBeaconRepository, estudanteRepository, currentUser,
            rateLimitService, hashService, properties, CLOCK);
    }

    private DetectarPresencasBleUseCase detector() {
        return new DetectarPresencasBleUseCase(aulaRepository, matriculaRepository, presencaRepository,
            tokenBeaconRepository, usuarioRepository, turmaAccessPolicy, auditoriaService, currentUser,
            rateLimitService, hashService, properties, CLOCK);
    }
}
