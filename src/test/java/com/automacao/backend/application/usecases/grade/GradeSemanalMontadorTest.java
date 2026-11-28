package com.automacao.backend.application.usecases.grade;

import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse.SlotGrade;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.Usuario;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeSemanalMontadorTest {

    @Test
    void deveAgruparBlocosConsecutivosDaMesmaTurmaEOrdenarPorDia() {
        Turma calculo = turma("MAT101", "Cálculo I", "Ada");
        Turma fisica = turma("FIS101", "Física I", "Grace");

        List<HorarioAula> horarios = List.of(
            horario(calculo, DayOfWeek.WEDNESDAY, "20:15", "21:00", "Lab 2"),
            horario(calculo, DayOfWeek.MONDAY, "18:40", "19:20", "Sala 101"), // fora de ordem de propósito
            horario(calculo, DayOfWeek.MONDAY, "18:00", "18:40", "Sala 101"),
            horario(fisica, DayOfWeek.MONDAY, "19:20", "20:00", "Sala 101")   // consecutivo, mas outra turma
        );

        GradeSemanalResponse grade = GradeSemanalMontador.montar(periodo(), horarios);

        assertEquals(List.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), grade.dias().stream().map(d -> d.diaSemana()).toList());

        List<SlotGrade> segunda = grade.dias().get(0).slots();
        assertEquals(2, segunda.size());
        assertEquals(LocalTime.parse("18:00"), segunda.get(0).horaInicio());
        assertEquals(LocalTime.parse("19:20"), segunda.get(0).horaFim(), "18:00–18:40 + 18:40–19:20 viram um único slot");
        assertEquals("MAT101", segunda.get(0).disciplinaCodigo());
        assertEquals("Ada", segunda.get(0).professorNome());
        assertEquals("FIS101", segunda.get(1).disciplinaCodigo());
    }

    @Test
    void naoAgrupaBlocosConsecutivosEmSalasDiferentes() {
        Turma calculo = turma("MAT101", "Cálculo I", "Ada");

        GradeSemanalResponse grade = GradeSemanalMontador.montar(periodo(), List.of(
            horario(calculo, DayOfWeek.MONDAY, "18:00", "18:40", "Sala 101"),
            horario(calculo, DayOfWeek.MONDAY, "18:40", "19:20", "Lab 2")
        ));

        assertEquals(2, grade.dias().get(0).slots().size());
    }

    private PeriodoLetivo periodo() {
        PeriodoLetivo p = new PeriodoLetivo();
        p.setId(UUID.randomUUID());
        p.setNome("2026-1");
        p.setDataInicio(LocalDate.of(2026, 3, 2));
        p.setDataFim(LocalDate.of(2026, 7, 10));
        return p;
    }

    private Turma turma(String codigoDisciplina, String nomeDisciplina, String nomeProfessor) {
        Disciplina d = new Disciplina();
        d.setCodigo(codigoDisciplina);
        d.setNome(nomeDisciplina);
        Usuario u = new Usuario();
        u.setNome(nomeProfessor);
        Professor p = new Professor();
        p.setUsuario(u);
        Turma t = new Turma();
        t.setId(UUID.randomUUID());
        t.setCodigo("A");
        t.setDisciplina(d);
        t.setProfessor(p);
        return t;
    }

    private HorarioAula horario(Turma t, DayOfWeek dia, String inicio, String fim, String sala) {
        HorarioAula h = new HorarioAula();
        h.setTurma(t);
        h.setDiaSemana(dia);
        h.setHoraInicio(LocalTime.parse(inicio));
        h.setHoraFim(LocalTime.parse(fim));
        h.setSala(sala);
        h.setStatus(true);
        return h;
    }
}
