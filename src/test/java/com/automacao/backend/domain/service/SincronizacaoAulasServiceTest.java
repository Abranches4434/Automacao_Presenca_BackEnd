package com.automacao.backend.domain.service;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.service.SincronizacaoAulasService.ResultadoSincronizacao;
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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SincronizacaoAulasServiceTest {

    @Mock
    private AulaRepository aulaRepository;
    @Mock
    private HorarioAulaRepository horarioAulaRepository;
    @Mock
    private DiaNaoLetivoRepository diaNaoLetivoRepository;
    @Mock
    private PresencaRepository presencaRepository;

    private SincronizacaoAulasService service;
    private Turma turma;

    @BeforeEach
    void setUp() {
        // hoje = 17/03/2026
        Clock clock = Clock.fixed(Instant.parse("2026-03-17T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        service = new SincronizacaoAulasService(
            aulaRepository, horarioAulaRepository, diaNaoLetivoRepository, presencaRepository, new GeradorAulasService(), clock);

        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setId(UUID.randomUUID());
        periodo.setDataInicio(LocalDate.of(2026, 3, 2));
        periodo.setDataFim(LocalDate.of(2026, 3, 31));

        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setPeriodoLetivo(periodo);
        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
    }

    @Test
    void aulaInvalidadaSemConteudoERemovidaEComConteudoECancelada() {
        HorarioAula desativado = new HorarioAula();
        desativado.setId(UUID.randomUUID());
        desativado.setDiaSemana(DayOfWeek.WEDNESDAY);
        desativado.setHoraInicio(LocalTime.parse("20:15"));
        desativado.setHoraFim(LocalTime.parse("21:00"));
        desativado.setStatus(false);

        Aula intocada = aula(desativado, LocalDate.of(2026, 3, 18), null);
        Aula comConteudo = aula(desativado, LocalDate.of(2026, 3, 25), "Limites — preparado com antecedência");

        when(horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId())).thenReturn(List.of());
        when(diaNaoLetivoRepository.findAplicaveisAoPeriodo(turma.getPeriodoLetivo().getId())).thenReturn(List.of());
        when(aulaRepository.findByTurmaIdAndHorarioAulaIsNotNull(turma.getId())).thenReturn(List.of(intocada, comConteudo));

        ResultadoSincronizacao resultado = service.sincronizar(turma, LocalDate.of(2026, 3, 17));

        assertEquals(1, resultado.removidas());
        assertEquals(1, resultado.canceladas());
        verify(aulaRepository).deleteAll(List.of(intocada));
        assertEquals(AulaStatus.CANCELADA, comConteudo.getStatus());
        assertEquals(SincronizacaoAulasService.MOTIVO_CANCELAMENTO_AUTOMATICO, comConteudo.getMotivoCancelamento());
    }

    @Test
    void aulaInvalidadaComPresencaLancadaECanceladaNuncaRemovida() {
        HorarioAula desativado = new HorarioAula();
        desativado.setId(UUID.randomUUID());
        desativado.setDiaSemana(DayOfWeek.TUESDAY);
        desativado.setHoraInicio(LocalTime.parse("08:00"));
        desativado.setHoraFim(LocalTime.parse("08:40"));
        desativado.setStatus(false);
        Aula hojeComPresenca = aula(desativado, LocalDate.of(2026, 3, 17), null);

        when(horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId())).thenReturn(List.of());
        when(diaNaoLetivoRepository.findAplicaveisAoPeriodo(turma.getPeriodoLetivo().getId())).thenReturn(List.of());
        when(aulaRepository.findByTurmaIdAndHorarioAulaIsNotNull(turma.getId())).thenReturn(List.of(hojeComPresenca));
        when(presencaRepository.findAulaIdsComPresenca(List.of(hojeComPresenca.getId()))).thenReturn(Set.of(hojeComPresenca.getId()));

        ResultadoSincronizacao resultado = service.sincronizar(turma, LocalDate.of(2026, 3, 17));

        assertEquals(0, resultado.removidas());
        assertEquals(1, resultado.canceladas());
        assertEquals(AulaStatus.CANCELADA, hojeComPresenca.getStatus());
        verify(aulaRepository, never()).deleteAll(any());
    }

    @Test
    void reconciliacaoAutomaticaNaoAtuaEmTurmaSemAulasGeradas() {
        when(aulaRepository.existsByTurmaId(turma.getId())).thenReturn(false);

        service.reconciliarSeHouverAulas(turma);

        verify(aulaRepository, never()).findByTurmaIdAndHorarioAulaIsNotNull(any());
    }

    private Aula aula(HorarioAula horario, LocalDate data, String conteudo) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(turma);
        aula.setHorarioAula(horario);
        aula.setData(data);
        aula.definirHorario(horario.getHoraInicio(), horario.getHoraFim());
        aula.setStatus(AulaStatus.AGENDADA);
        aula.setConteudo(conteudo);
        return aula;
    }
}
