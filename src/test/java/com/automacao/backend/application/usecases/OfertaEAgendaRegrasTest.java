package com.automacao.backend.application.usecases;

import com.automacao.backend.application.dto.aula.AulaCancelRequest;
import com.automacao.backend.application.dto.aula.AulaExtraRequest;
import com.automacao.backend.application.dto.turma.TurmaUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.application.usecases.aula.AddAulaExtraUseCase;
import com.automacao.backend.application.usecases.aula.CancelAulaUseCase;
import com.automacao.backend.application.usecases.disciplina.DisableDisciplinaUseCase;
import com.automacao.backend.application.usecases.periodoletivo.DisablePeriodoLetivoUseCase;
import com.automacao.backend.application.usecases.professor.DisableProfessorUseCase;
import com.automacao.backend.application.usecases.turma.CancelTurmaUseCase;
import com.automacao.backend.application.usecases.turma.UpdateTurmaUseCase;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ConflitoAulaService;
import com.automacao.backend.domain.service.ConflitoHorarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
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

@ExtendWith(MockitoExtension.class)
class OfertaEAgendaRegrasTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-17T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock
    private TurmaRepository turmaRepository;
    @Mock
    private ProfessorRepository professorRepository;
    @Mock
    private DisciplinaRepository disciplinaRepository;
    @Mock
    private PeriodoLetivoRepository periodoLetivoRepository;
    @Mock
    private HorarioAulaRepository horarioAulaRepository;
    @Mock
    private AulaRepository aulaRepository;
    @Mock
    private CurrentUser currentUser;
    @Mock
    private MatriculaRepository matriculaRepository;

    private Turma turma;
    private Professor professor;

    @BeforeEach
    void setUp() {
        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setId(UUID.randomUUID());
        periodo.setDataInicio(LocalDate.of(2026, 3, 2));
        periodo.setDataFim(LocalDate.of(2026, 6, 30));

        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());

        professor = new Professor();
        professor.setId(UUID.randomUUID());
        professor.setStatus(true);

        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setDisciplina(disciplina);
        turma.setPeriodoLetivo(periodo);
        turma.setProfessor(professor);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
    }

    // ---------- RN-DES-03 / 05 / 06 ----------

    @Test
    void rnDes03_naoDeveDesativarProfessorComTurmaAtiva() {
        when(professorRepository.findById(professor.getId())).thenReturn(Optional.of(professor));
        when(turmaRepository.existsByProfessorIdAndSituacaoIn(professor.getId(), TurmaSituacao.ativas())).thenReturn(true);

        var useCase = new DisableProfessorUseCase(professorRepository, turmaRepository);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(professor.getId()));
        assertEquals(true, professor.getStatus());
    }

    @Test
    void rnDes05_naoDeveDesativarDisciplinaComTurmaAtiva() {
        Disciplina disciplina = turma.getDisciplina();
        disciplina.setStatus(true);
        when(disciplinaRepository.findById(disciplina.getId())).thenReturn(Optional.of(disciplina));
        when(turmaRepository.existsByDisciplinaIdAndSituacaoIn(disciplina.getId(), TurmaSituacao.ativas())).thenReturn(true);

        var useCase = new DisableDisciplinaUseCase(disciplinaRepository, turmaRepository);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(disciplina.getId()));
    }

    @Test
    void rnDes06_naoDeveDesativarPeriodoComTurmaAtiva() {
        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        periodo.setStatus(true);
        when(periodoLetivoRepository.findById(periodo.getId())).thenReturn(Optional.of(periodo));
        when(turmaRepository.existsByPeriodoLetivoIdAndSituacaoIn(periodo.getId(), TurmaSituacao.ativas())).thenReturn(true);

        var useCase = new DisablePeriodoLetivoUseCase(periodoLetivoRepository, turmaRepository);

        assertThrows(BusinessRuleException.class, () -> useCase.execute(periodo.getId()));
    }

    // ---------- RN-TUR-04 ----------

    @Test
    void rnTur04_trocarProfessorDeveRevalidarConflitoDeHorario() {
        Professor novo = new Professor();
        novo.setId(UUID.randomUUID());
        novo.setStatus(true);

        HorarioAula horario = new HorarioAula();
        horario.setId(UUID.randomUUID());
        horario.setDiaSemana(DayOfWeek.MONDAY);
        horario.setHoraInicio(LocalTime.parse("18:00"));
        horario.setHoraFim(LocalTime.parse("18:40"));

        when(turmaRepository.findByIdForUpdate(turma.getId())).thenReturn(Optional.of(turma));
        when(professorRepository.findById(novo.getId())).thenReturn(Optional.of(novo));
        when(horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId()))
            .thenReturn(List.of(horario));
        when(horarioAulaRepository.existsConflitoProfessor(
            eq(novo.getId()), eq(turma.getPeriodoLetivo().getId()), any(), eq(DayOfWeek.MONDAY),
            any(), any(), eq(turma.getId()), any())).thenReturn(true);

        var useCase = new UpdateTurmaUseCase(
            turmaRepository, professorRepository, horarioAulaRepository, aulaRepository, matriculaRepository,
            new ConflitoHorarioService(horarioAulaRepository), new ConflitoAulaService(aulaRepository), CLOCK);

        assertThrows(BusinessRuleException.class,
            () -> useCase.execute(turma.getId(), new TurmaUpdateRequest(novo.getId(), "A", 40)));
        assertEquals(professor, turma.getProfessor());
    }

    // ---------- RN-AUL-05 / 07 ----------

    @Test
    void rnAul05_aulaExtraNaoPodeSerRegularNemForaDoPeriodo() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));
        var useCase = addAulaExtraUseCase();

        assertThrows(InvalidDataException.class, () -> useCase.execute(extra(AulaTipo.REGULAR, LocalDate.of(2026, 4, 4))));
        assertThrows(BusinessRuleException.class, () -> useCase.execute(extra(AulaTipo.REPOSICAO, LocalDate.of(2026, 7, 4))));
        verify(aulaRepository, never()).save(any());
    }

    @Test
    void rnAul05_aulaExtraComConflitoDoProfessorNaDataEhRejeitada() {
        when(currentUser.isAdmin()).thenReturn(true);
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));
        when(aulaRepository.existsConflitoProfessorNaData(
            eq(professor.getId()), any(), eq(LocalDate.of(2026, 4, 4)), any(), any(), any(), any())).thenReturn(true);

        assertThrows(BusinessRuleException.class,
            () -> addAulaExtraUseCase().execute(extra(AulaTipo.REPOSICAO, LocalDate.of(2026, 4, 4))));
    }

    @Test
    void rnPre10_professorNaoCriaAulaEmTurmaAlheia() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(UUID.randomUUID()));
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));

        assertThrows(ForbiddenOperationException.class,
            () -> addAulaExtraUseCase().execute(extra(AulaTipo.EXTRA, LocalDate.of(2026, 4, 4))));
    }

    @Test
    void rnAul05_aulaExtraValidaEhCriadaSemHorario() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.professorId()).thenReturn(Optional.of(professor.getId()));
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));

        var response = addAulaExtraUseCase().execute(extra(AulaTipo.REPOSICAO, LocalDate.of(2026, 4, 4)));

        assertEquals(AulaTipo.REPOSICAO, response.tipo());
        assertEquals(null, response.horarioAulaId());
        assertEquals(120, response.duracaoMinutos());
        verify(aulaRepository).save(any(Aula.class));
    }

    @Test
    void rnAul07_cancelarAulaExigeQueNaoEstejaEncerrada() {
        when(currentUser.isAdmin()).thenReturn(true);
        Aula encerrada = aula(AulaStatus.ENCERRADA, LocalDate.of(2026, 3, 16));
        Aula agendada = aula(AulaStatus.AGENDADA, LocalDate.of(2026, 3, 23));
        when(aulaRepository.findById(encerrada.getId())).thenReturn(Optional.of(encerrada));
        when(aulaRepository.findById(agendada.getId())).thenReturn(Optional.of(agendada));

        var useCase = new CancelAulaUseCase(aulaRepository, new TurmaAccessPolicy(currentUser));

        assertThrows(BusinessRuleException.class, () -> useCase.execute(encerrada.getId(), new AulaCancelRequest("Greve")));
        useCase.execute(agendada.getId(), new AulaCancelRequest("  Greve  "));
        assertEquals(AulaStatus.CANCELADA, agendada.getStatus());
        assertEquals("Greve", agendada.getMotivoCancelamento());
    }

    @Test
    void rnTur07_cancelarTurmaCancelaAulasFuturasEMatriculasVigentes() {
        Aula futura = aula(AulaStatus.AGENDADA, LocalDate.of(2026, 3, 23));
        Matricula trancada = new Matricula();
        trancada.setSituacao(MatriculaSituacao.TRANCADA);
        when(turmaRepository.findById(turma.getId())).thenReturn(Optional.of(turma));
        when(aulaRepository.findByTurmaIdAndStatusAndDataGreaterThanEqual(turma.getId(), AulaStatus.AGENDADA, LocalDate.of(2026, 3, 17)))
            .thenReturn(List.of(futura));
        when(matriculaRepository.findByTurmaIdAndSituacaoIn(turma.getId(), MatriculaSituacao.emCurso()))
            .thenReturn(List.of(trancada));

        new CancelTurmaUseCase(turmaRepository, aulaRepository, matriculaRepository, CLOCK).execute(turma.getId());

        assertEquals(TurmaSituacao.CANCELADA, turma.getSituacao());
        assertEquals(AulaStatus.CANCELADA, futura.getStatus());
        assertEquals(MatriculaSituacao.CANCELADA, trancada.getSituacao());
        assertEquals("Turma cancelada.", trancada.getMotivoCancelamento());
    }

    private AddAulaExtraUseCase addAulaExtraUseCase() {
        return new AddAulaExtraUseCase(
            turmaRepository, aulaRepository, new ConflitoAulaService(aulaRepository), new TurmaAccessPolicy(currentUser));
    }

    private AulaExtraRequest extra(AulaTipo tipo, LocalDate data) {
        return new AulaExtraRequest(turma.getId(), tipo, data, LocalTime.parse("08:00"), LocalTime.parse("10:00"), "Sala 3", null);
    }

    private Aula aula(AulaStatus status, LocalDate data) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setData(data);
        aula.definirHorario(LocalTime.parse("18:00"), LocalTime.parse("18:40"));
        aula.setStatus(status);
        return aula;
    }
}
