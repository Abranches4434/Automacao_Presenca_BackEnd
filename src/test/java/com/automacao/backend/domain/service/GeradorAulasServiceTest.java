package com.automacao.backend.domain.service;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.service.GeradorAulasService.PlanoAulas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Período de teste: 02/03/2026 (segunda) a 31/03/2026 (terça).
 * Segundas: 2, 9, 16, 23, 30 (5) · Quartas: 4, 11, 18, 25 (4) · Quintas: 5, 12, 19, 26 · Sextas: 6, 13, 20, 27.
 */
class GeradorAulasServiceTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 3, 2);
    private static final LocalDate FIM = LocalDate.of(2026, 3, 31);
    private static final LocalDate ANTES_DO_PERIODO = LocalDate.of(2026, 3, 1);

    private final GeradorAulasService gerador = new GeradorAulasService();

    private Turma turma;
    private HorarioAula seg1;
    private HorarioAula seg2;
    private HorarioAula qua;

    @BeforeEach
    void setUp() {
        PeriodoLetivo periodo = new PeriodoLetivo();
        periodo.setId(UUID.randomUUID());
        periodo.setDataInicio(INICIO);
        periodo.setDataFim(FIM);

        turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setPeriodoLetivo(periodo);

        // Exemplo do Cálculo I (§5.5)
        seg1 = horario(DayOfWeek.MONDAY, "18:00", "18:40", "Sala 101");
        seg2 = horario(DayOfWeek.MONDAY, "18:40", "19:20", "Sala 101");
        qua = horario(DayOfWeek.WEDNESDAY, "20:15", "21:00", "Lab 2");
    }

    @Test
    void calculoI_deveGerarUmaAulaPorSlotPorSemanaComDuracaoCopiada() {
        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO);

        assertEquals(14, plano.novas().size()); // 5 + 5 + 4
        assertEquals(0, plano.ignoradas());
        assertEquals(0, plano.puladasPorDiaNaoLetivo());

        List<Aula> segunda09 = plano.novas().stream().filter(a -> a.getData().equals(LocalDate.of(2026, 3, 9))).toList();
        assertEquals(2, segunda09.size(), "Cada bloco de horário gera a sua própria aula");

        Aula quarta = plano.novas().stream().filter(a -> a.getHorarioAula() == qua).findFirst().orElseThrow();
        assertEquals(45, quarta.getDuracaoMinutos());
        assertEquals("Lab 2", quarta.getSala());
        assertEquals(AulaTipo.REGULAR, quarta.getTipo());
        assertEquals(AulaStatus.AGENDADA, quarta.getStatus());
        assertTrue(plano.novas().stream().allMatch(a -> a.getTurma() == turma));
        assertTrue(plano.novas().stream().allMatch(a -> a.getData().getDayOfWeek() == a.getHorarioAula().getDiaSemana()));
    }

    @Test
    void rnAul02_devePularDiasNaoLetivos() {
        Set<LocalDate> feriados = Set.of(LocalDate.of(2026, 3, 16));

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua), feriados, List.of(), INICIO, ANTES_DO_PERIODO);

        assertEquals(12, plano.novas().size());
        assertEquals(2, plano.puladasPorDiaNaoLetivo());
        assertTrue(plano.novas().stream().noneMatch(a -> a.getData().equals(LocalDate.of(2026, 3, 16))));
    }

    @Test
    void rnAul03_reexecutarNaoDuplica() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();

        PlanoAulas segundaExecucao = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), geradas, INICIO, ANTES_DO_PERIODO);

        assertEquals(0, segundaExecucao.novas().size());
        assertEquals(14, segundaExecucao.ignoradas());
        assertEquals(0, segundaExecucao.invalidadas().size());
        assertEquals(0, segundaExecucao.atualizadas().size());
    }

    @Test
    void rnAul06_desativarHorarioInvalidaSomenteAulasFuturasAgendadas() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();
        LocalDate hoje = LocalDate.of(2026, 3, 17);
        aulaEm(geradas, qua, LocalDate.of(2026, 3, 18)).setStatus(AulaStatus.CHAMADA_ABERTA); // não pode ser tocada
        qua.setStatus(false);

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2), Set.of(), geradas, hoje, hoje);

        assertEquals(1, plano.invalidadas().size(), "Só a quarta 25/03 (futura e AGENDADA); 04 e 11 são passadas, 18 tem chamada");
        assertEquals(LocalDate.of(2026, 3, 25), plano.invalidadas().get(0).getData());
        assertEquals(0, plano.novas().size());
    }

    @Test
    void rnAul06_alterarHorarioAtualizaSomenteAulasFuturas() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();
        LocalDate hoje = LocalDate.of(2026, 3, 17);
        seg1.setHoraInicio(LocalTime.parse("17:50"));

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), geradas, hoje, hoje);

        assertEquals(2, plano.atualizadas().size()); // 23/03 e 30/03
        assertEquals(LocalTime.parse("17:50"), aulaEm(geradas, seg1, LocalDate.of(2026, 3, 23)).getHoraInicio());
        assertEquals(50, aulaEm(geradas, seg1, LocalDate.of(2026, 3, 23)).getDuracaoMinutos());
        assertEquals(LocalTime.parse("18:00"), aulaEm(geradas, seg1, LocalDate.of(2026, 3, 9)).getHoraInicio(), "Histórico preservado");
    }

    @Test
    void rnAul06_mudarDiaDaSemanaRemoveAsFuturasECriaNoNovoDia() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();
        LocalDate hoje = LocalDate.of(2026, 3, 17);
        qua.setDiaSemana(DayOfWeek.THURSDAY);

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), geradas, hoje, hoje);

        assertEquals(List.of(LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 25)),
            plano.invalidadas().stream().map(Aula::getData).sorted().toList());
        assertEquals(List.of(LocalDate.of(2026, 3, 19), LocalDate.of(2026, 3, 26)),
            plano.novas().stream().map(Aula::getData).sorted().toList());
    }

    @Test
    void rnAul06_diaNaoLetivoNovoInvalidaAulaFutura() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();
        LocalDate hoje = LocalDate.of(2026, 3, 17);

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(LocalDate.of(2026, 3, 23)), geradas, hoje, hoje);

        assertEquals(2, plano.invalidadas().size());
        assertTrue(plano.invalidadas().stream().allMatch(a -> a.getData().equals(LocalDate.of(2026, 3, 23))));
    }

    @Test
    void reconciliacaoSoCriaAulasAPartirDaDataInformada() {
        List<Aula> geradas = gerador.planejar(turma, List.of(seg1, seg2, qua), Set.of(), List.of(), INICIO, ANTES_DO_PERIODO).novas();
        LocalDate hoje = LocalDate.of(2026, 3, 17);
        HorarioAula sexta = horario(DayOfWeek.FRIDAY, "19:00", "19:40", null);

        PlanoAulas plano = gerador.planejar(turma, List.of(seg1, seg2, qua, sexta), Set.of(), geradas, hoje, hoje);

        assertEquals(List.of(LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 27)),
            plano.novas().stream().map(Aula::getData).sorted().toList());
    }

    private HorarioAula horario(DayOfWeek dia, String inicio, String fim, String sala) {
        HorarioAula h = new HorarioAula();
        h.setId(UUID.randomUUID());
        h.setTurma(turma);
        h.setDiaSemana(dia);
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFim(LocalTime.parse(fim));
        h.setSala(sala);
        h.setStatus(true);
        return h;
    }

    private Aula aulaEm(List<Aula> aulas, HorarioAula horario, LocalDate data) {
        return aulas.stream()
            .filter(a -> a.getHorarioAula() == horario && a.getData().equals(data))
            .findFirst()
            .orElseThrow();
    }
}
