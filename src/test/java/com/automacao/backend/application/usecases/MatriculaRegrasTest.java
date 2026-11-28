package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.matricula.MatriculaRequest;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.dto.turma.TurmaUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.usecases.estudante.DisableEstudanteUseCase;
import com.automacao.backend.application.usecases.matricula.AddMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.CancelMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.LockMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.UnlockMatriculaUseCase;
import com.automacao.backend.application.usecases.turma.StartTurmaUseCase;
import com.automacao.backend.application.usecases.turma.UpdateTurmaUseCase;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.SituacaoAcademica;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ConflitoAulaService;
import com.automacao.backend.domain.service.ConflitoHorarioService;
import com.automacao.backend.domain.service.RegrasMatriculaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regras da F5 (§6.5) e suas integrações com turma/estudante. Hoje = 10/03/2026. */
@ExtendWith(MockitoExtension.class)
class MatriculaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock
    private MatriculaRepository matriculaRepository;
    @Mock
    private TurmaRepository turmaRepository;
    @Mock
    private EstudanteRepository estudanteRepository;
    @Mock
    private HorarioAulaRepository horarioAulaRepository;
    @Mock
    private ProfessorRepository professorRepository;
    @Mock
    private AulaRepository aulaRepository;
    @Mock
    private com.automacao.backend.domain.repository.PreRequisitoRepository preRequisitoRepository;
    @Mock
    private com.automacao.backend.domain.repository.MatrizCurricularRepository matrizCurricularRepository;

    private RegrasMatriculaService regras;
    private Turma turma;
    private Estudante estudante;

    @BeforeEach
    void setUp() {
        regras = new RegrasMatriculaService(matriculaRepository, horarioAulaRepository, new AcademicoProperties(),
            preRequisitoRepository, matrizCurricularRepository);

        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setId(UUID.randomUUID());
        periodo.setDataInicio(LocalDate.of(2026, 3, 2)); // prazo de matrícula tardia: 17/03
        periodo.setDataFim(LocalDate.of(2026, 7, 10));
        periodo.setSituacao(PeriodoSituacao.EM_ANDAMENTO);

        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());

        Professor professor = new Professor();
        professor.setId(UUID.randomUUID());
        professor.setStatus(true);

        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setCodigo("A");
        turma.setDisciplina(disciplina);
        turma.setPeriodoLetivo(periodo);
        turma.setProfessor(professor);
        turma.setVagas(2);
        turma.setSituacao(TurmaSituacao.ABERTA);

        Usuario usuario = new Usuario();
        usuario.setStatus(true);
        estudante = new Estudante();
        estudante.setId(UUID.randomUUID());
        estudante.setUsuario(usuario);
        estudante.setStatus(true);
        estudante.setSituacaoAcademica(SituacaoAcademica.ATIVO);
        com.automacao.backend.domain.Curso curso = new com.automacao.backend.domain.Curso();
        curso.setId(UUID.randomUUID());
        estudante.setCurso(curso);
    }

    // ---------- AddMatricula ----------

    @Test
    void deveMatricularQuandoTodasAsRegrasPassam() {
        stubBuscas();

        MatriculaResponse response = addMatricula().execute(request());

        assertEquals(MatriculaSituacao.ATIVA, response.situacao());
        assertEquals(LocalDateTime.of(2026, 3, 10, 12, 0), response.matriculadaEm(), "Momento vem do Clock da aplicação");
        verify(matriculaRepository).save(any(Matricula.class));
        verify(turmaRepository).findByIdForUpdate(turma.getId()); // RN-MAT-03: lock da turma
    }

    @Test
    void rnMat01_estudanteNaoAtivoNaoMatricula() {
        estudante.setSituacaoAcademica(SituacaoAcademica.TRANCADO);
        stubBuscas();

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
        verify(matriculaRepository, never()).save(any());
    }

    @Test
    void rnMat02_turmaEmAndamentoSoAceitaAteOPrazoDeMatriculaTardia() {
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
        turma.getPeriodoLetivo().setDataInicio(LocalDate.of(2026, 2, 1)); // prazo terminou em 16/02
        stubBuscas();

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat02_turmaCanceladaNaoAceitaMatricula() {
        turma.setSituacao(TurmaSituacao.CANCELADA);
        stubBuscas();

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat04_matriculaDuplicadaRetorna409() {
        stubBuscas();
        when(matriculaRepository.existsByEstudanteIdAndTurmaIdAndSituacaoNot(
            estudante.getId(), turma.getId(), MatriculaSituacao.CANCELADA)).thenReturn(true);

        assertThrows(DataAlreadyRegistered.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat06_mesmaDisciplinaNoMesmoPeriodoEhVedada() {
        stubBuscas();
        when(matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndTurmaPeriodoLetivoIdAndSituacaoIn(
            estudante.getId(), turma.getDisciplina().getId(), turma.getPeriodoLetivo().getId(), MatriculaSituacao.emCurso()))
            .thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat07_disciplinaJaAprovadaEhVedada() {
        stubBuscas();
        when(matriculaRepository.existsByEstudanteIdAndTurmaDisciplinaIdAndSituacao(
            estudante.getId(), turma.getDisciplina().getId(), MatriculaSituacao.APROVADO)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat03_semVagaNaoMatricula() {
        stubBuscas();
        when(matriculaRepository.countByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA)).thenReturn(2L);

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
        verify(matriculaRepository, never()).save(any());
    }

    @Test
    void rnMat05_conflitoDeHorarioComOutraTurmaDoPeriodoEhVedado() {
        stubBuscas();
        Turma outra = new Turma();
        outra.setId(UUID.randomUUID());
        outra.setCodigo("B");
        when(horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId()))
            .thenReturn(List.of(horario(turma, DayOfWeek.MONDAY, "18:00", "19:00")));
        when(horarioAulaRepository.findHorariosAtivosDoEstudante(estudante.getId(), turma.getPeriodoLetivo().getId(), TurmaSituacao.ativas()))
            .thenReturn(List.of(horario(outra, DayOfWeek.MONDAY, "18:30", "19:30")));

        assertThrows(BusinessRuleException.class, () -> addMatricula().execute(request()));
    }

    @Test
    void rnMat05_blocoConsecutivoNaoConflita() {
        stubBuscas();
        Turma outra = new Turma();
        outra.setId(UUID.randomUUID());
        when(horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId()))
            .thenReturn(List.of(horario(turma, DayOfWeek.MONDAY, "18:00", "18:40")));
        when(horarioAulaRepository.findHorariosAtivosDoEstudante(estudante.getId(), turma.getPeriodoLetivo().getId(), TurmaSituacao.ativas()))
            .thenReturn(List.of(horario(outra, DayOfWeek.MONDAY, "18:40", "19:20")));

        addMatricula().execute(request());
        verify(matriculaRepository).save(any(Matricula.class));
    }

    // ---------- Cancelar / trancar / destrancar ----------

    @Test
    void rnMat10_naoCancelaMatriculaDeTurmaEncerradaECancelaAsDemais() {
        Matricula encerrada = matricula(MatriculaSituacao.ATIVA);
        encerrada.getTurma().setSituacao(TurmaSituacao.ENCERRADA);
        Matricula ativa = matricula(MatriculaSituacao.ATIVA);
        ativa.setTurma(outraTurmaAtiva());
        when(matriculaRepository.findById(encerrada.getId())).thenReturn(Optional.of(encerrada));
        when(matriculaRepository.findById(ativa.getId())).thenReturn(Optional.of(ativa));

        var useCase = new CancelMatriculaUseCase(matriculaRepository, CLOCK);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(encerrada.getId()));
        useCase.execute(ativa.getId());
        assertEquals(MatriculaSituacao.CANCELADA, ativa.getSituacao());
        assertEquals(LocalDateTime.of(2026, 3, 10, 12, 0), ativa.getCanceladaEm());
    }

    @Test
    void rnMat11_trancarRespeitaPrazo() {
        Matricula noPrazo = matricula(MatriculaSituacao.ATIVA);
        Matricula foraDoPrazo = matricula(MatriculaSituacao.ATIVA);
        foraDoPrazo.setTurma(outraTurmaAtiva());
        foraDoPrazo.getTurma().getPeriodoLetivo().setDataInicio(LocalDate.of(2026, 2, 1));
        when(matriculaRepository.findById(noPrazo.getId())).thenReturn(Optional.of(noPrazo));
        when(matriculaRepository.findById(foraDoPrazo.getId())).thenReturn(Optional.of(foraDoPrazo));

        var useCase = new LockMatriculaUseCase(matriculaRepository, regras, CLOCK);

        useCase.execute(noPrazo.getId());
        assertEquals(MatriculaSituacao.TRANCADA, noPrazo.getSituacao());
        assertThrows(BusinessRuleException.class, () -> useCase.execute(foraDoPrazo.getId()));
    }

    @Test
    void rnMat11_destrancarExigeVaga() {
        Matricula trancada = matricula(MatriculaSituacao.TRANCADA);
        when(matriculaRepository.findById(trancada.getId())).thenReturn(Optional.of(trancada));
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(matriculaRepository.countByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA)).thenReturn(2L);

        var useCase = new UnlockMatriculaUseCase(matriculaRepository, turmaRepository, regras);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(trancada.getId()));
        assertEquals(MatriculaSituacao.TRANCADA, trancada.getSituacao());
    }

    // ---------- Integrações com estudante/turma ----------

    @Test
    void rnDes02_naoDesativaEstudanteComMatriculaEmCurso() {
        when(estudanteRepository.findById(estudante.getId())).thenReturn(Optional.of(estudante));
        when(matriculaRepository.existsByEstudanteIdAndSituacaoInAndTurmaSituacaoIn(
            estudante.getId(), MatriculaSituacao.emCurso(), TurmaSituacao.ativas())).thenReturn(true);

        var useCase = new DisableEstudanteUseCase(estudanteRepository, matriculaRepository);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(estudante.getId()));
        assertEquals(true, estudante.getStatus());
    }

    @Test
    void rnTur03_naoReduzVagasAbaixoDaOcupacao() {
        turma.setVagas(30);
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(professorRepository.findById(turma.getProfessor().getId())).thenReturn(Optional.of(turma.getProfessor()));
        when(matriculaRepository.countByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA)).thenReturn(25L);

        var useCase = new UpdateTurmaUseCase(turmaRepository, professorRepository, horarioAulaRepository, aulaRepository,
            matriculaRepository, new ConflitoHorarioService(horarioAulaRepository), new ConflitoAulaService(aulaRepository), CLOCK);

        assertThrows(BusinessRuleException.class,
            () -> useCase.execute(turma.getId(), new TurmaUpdateRequest(turma.getProfessor().getId(), "A", 20)));
        assertEquals(30, turma.getVagas());
    }

    @Test
    void rnTur06_iniciarTurmaExigeMatriculaAtiva() {
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));
        when(horarioAulaRepository.countByTurmaIdAndStatusTrue(turma.getId())).thenReturn(3L);
        when(matriculaRepository.existsByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA)).thenReturn(false);

        var useCase = new StartTurmaUseCase(turmaRepository, horarioAulaRepository, matriculaRepository);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(turma.getId()));
        assertEquals(TurmaSituacao.ABERTA, turma.getSituacao());
    }

    // ---------- helpers ----------

    private AddMatriculaUseCase addMatricula() {
        return new AddMatriculaUseCase(matriculaRepository, turmaRepository, estudanteRepository, regras, CLOCK);
    }

    private MatriculaRequest request() {
        return new MatriculaRequest(estudante.getId(), turma.getId());
    }

    private void stubBuscas() {
        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(estudanteRepository.findById(estudante.getId())).thenReturn(Optional.of(estudante));
    }

    private Matricula matricula(MatriculaSituacao situacao) {
        Matricula m = new Matricula();
        m.setId(UUID.randomUUID());
        m.setEstudante(estudante);
        m.setTurma(turma);
        m.setSituacao(situacao);
        return m;
    }

    private Turma outraTurmaAtiva() {
        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setDataInicio(LocalDate.of(2026, 3, 2));
        Turma t = new Turma();
        t.setId(UUID.randomUUID());
        t.setPeriodoLetivo(periodo);
        t.setSituacao(TurmaSituacao.EM_ANDAMENTO);
        return t;
    }

    private HorarioAula horario(Turma t, DayOfWeek dia, String inicio, String fim) {
        HorarioAula h = new HorarioAula();
        h.setId(UUID.randomUUID());
        h.setTurma(t);
        h.setDiaSemana(dia);
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFim(LocalTime.parse(fim));
        h.setStatus(true);
        return h;
    }
}
