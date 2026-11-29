package com.automacao.backend.config;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevSeedRunnerTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private CursoRepository cursoRepository;
    @Mock private DisciplinaRepository disciplinaRepository;
    @Mock private PeriodoLetivoRepository periodoLetivoRepository;
    @Mock private ProfessorRepository professorRepository;
    @Mock private EstudanteRepository estudanteRepository;
    @Mock private TurmaRepository turmaRepository;
    @Mock private HorarioAulaRepository horarioAulaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private AulaRepository aulaRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private final Clock clock = Clock.fixed(Instant.parse("2026-03-16T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void deveRodarSomenteNoProfileDev() {
        Profile profile = DevSeedRunner.class.getAnnotation(Profile.class);

        assertNotNull(profile);
        assertArrayEquals(new String[]{"dev"}, profile.value());
    }

    @Test
    void deveCriarTurmaAndamentoEAulaDoDia() {
        mockaRepositorios();

        runner().run();

        ArgumentCaptor<Turma> turma = ArgumentCaptor.forClass(Turma.class);
        verify(turmaRepository).save(turma.capture());
        assertEquals(TurmaSituacao.EM_ANDAMENTO, turma.getValue().getSituacao());
        assertEquals("T01-DEV", turma.getValue().getCodigo());

        ArgumentCaptor<Aula> aula = ArgumentCaptor.forClass(Aula.class);
        verify(aulaRepository).save(aula.capture());
        assertEquals(AulaStatus.AGENDADA, aula.getValue().getStatus());
        assertEquals(LocalDate.of(2026, 3, 16), aula.getValue().getData());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<Matricula>> matriculas = ArgumentCaptor.forClass(Iterable.class);
        verify(matriculaRepository).saveAll(matriculas.capture());
        assertEquals(2, StreamSupport.stream(matriculas.getValue().spliterator(), false).count());
    }

    @Test
    void naoDeveCriarNadaQuandoSeedJaAplicado() {
        when(usuarioRepository.existsByEmail(anyString())).thenReturn(true);

        runner().run();

        verify(usuarioRepository, never()).saveAll(any());
        verifyNoInteractions(turmaRepository, aulaRepository);
    }

    private DevSeedRunner runner() {
        return new DevSeedRunner(
            usuarioRepository,
            cursoRepository,
            disciplinaRepository,
            periodoLetivoRepository,
            professorRepository,
            estudanteRepository,
            turmaRepository,
            horarioAulaRepository,
            matriculaRepository,
            aulaRepository,
            passwordEncoder,
            clock
        );
    }

    @SuppressWarnings("unchecked")
    private void mockaRepositorios() {
        when(usuarioRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        when(usuarioRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(cursoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(disciplinaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(periodoLetivoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(professorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(estudanteRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(turmaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(horarioAulaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(matriculaRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(aulaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }
}
