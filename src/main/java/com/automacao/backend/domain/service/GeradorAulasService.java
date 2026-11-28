package com.automacao.backend.domain.service;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Algoritmo de geração e reconciliação de aulas regulares (RN-AUL-01 … RN-AUL-03, RN-AUL-06).
 * <p>
 * É puro: não acessa banco nem relógio. Recebe o estado atual e devolve um {@link PlanoAulas}
 * com o que deve ser criado, invalidado e atualizado; quem persiste é o {@link SincronizacaoAulasService}.
 * <ul>
 *   <li><b>Criação:</b> para cada horário ativo e cada data do período (a partir de {@code aPartirDe}) no mesmo
 *       dia da semana, cria uma aula, exceto em dias não letivos e quando já existe aula para (horário, data).</li>
 *   <li><b>Reconciliação:</b> só toca aulas <b>futuras</b> (data ≥ hoje) em {@code AGENDADA}. Aulas passadas,
 *       com chamada aberta/encerrada ou canceladas nunca são alteradas (histórico).</li>
 * </ul>
 */
@Service
public class GeradorAulasService {

    public PlanoAulas planejar(
        Turma turma,
        Collection<HorarioAula> horariosAtivos,
        Set<LocalDate> diasNaoLetivos,
        Collection<Aula> aulasRegularesExistentes,
        LocalDate aPartirDe,
        LocalDate hoje
    ) {
        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        LocalDate inicioPeriodo = periodo.getDataInicio();
        LocalDate fimPeriodo = periodo.getDataFim();

        Set<ChaveAula> existentes = new HashSet<>();
        List<Aula> invalidadas = new ArrayList<>();
        List<Aula> atualizadas = new ArrayList<>();

        // 1. Revisa as aulas existentes (reconciliação — RN-AUL-06)
        for (Aula aula : aulasRegularesExistentes) {
            HorarioAula horario = aula.getHorarioAula();
            if (horario == null) {
                continue;
            }
            existentes.add(new ChaveAula(horario.getId(), aula.getData()));

            if (aula.getStatus() != AulaStatus.AGENDADA || aula.getData().isBefore(hoje)) {
                continue;
            }

            LocalDate data = aula.getData();
            boolean continuaValida = Boolean.TRUE.equals(horario.getStatus())
                && !data.isBefore(inicioPeriodo)
                && !data.isAfter(fimPeriodo)
                && !diasNaoLetivos.contains(data)
                && data.getDayOfWeek() == horario.getDiaSemana();

            if (!continuaValida) {
                invalidadas.add(aula);
            } else if (!aula.getHoraInicio().equals(horario.getHoraInicio())
                || !aula.getHoraFim().equals(horario.getHoraFim())
                || !Objects.equals(aula.getSala(), horario.getSala())) {
                aula.definirHorario(horario.getHoraInicio(), horario.getHoraFim());
                aula.setSala(horario.getSala());
                atualizadas.add(aula);
            }
        }

        // 2. Cria as aulas que faltam (RN-AUL-01 / 02 / 03)
        List<Aula> novas = new ArrayList<>();
        int ignoradas = 0;
        int puladasPorDiaNaoLetivo = 0;
        LocalDate desde = aPartirDe.isAfter(inicioPeriodo) ? aPartirDe : inicioPeriodo;

        for (HorarioAula horario : horariosAtivos) {
            if (!Boolean.TRUE.equals(horario.getStatus())) {
                continue;
            }
            LocalDate data = desde.with(TemporalAdjusters.nextOrSame(horario.getDiaSemana()));
            for (; !data.isAfter(fimPeriodo); data = data.plusWeeks(1)) {
                if (diasNaoLetivos.contains(data)) {
                    puladasPorDiaNaoLetivo++;
                    continue;
                }
                if (existentes.contains(new ChaveAula(horario.getId(), data))) {
                    ignoradas++;
                    continue;
                }
                novas.add(novaAula(turma, horario, data));
            }
        }

        return new PlanoAulas(novas, invalidadas, atualizadas, ignoradas, puladasPorDiaNaoLetivo);
    }

    private Aula novaAula(Turma turma, HorarioAula horario, LocalDate data) {
        Aula aula = new Aula();
        aula.setTurma(turma);
        aula.setHorarioAula(horario);
        aula.setData(data);
        aula.definirHorario(horario.getHoraInicio(), horario.getHoraFim());
        aula.setSala(horario.getSala());
        aula.setTipo(AulaTipo.REGULAR);
        aula.setStatus(AulaStatus.AGENDADA);
        return aula;
    }

    private record ChaveAula(UUID horarioId, LocalDate data) { }

    /**
     * @param novas                  aulas a inserir
     * @param invalidadas            aulas futuras AGENDADA que deixaram de ser válidas (horário desativado/alterado,
     *                               fora do período ou em dia não letivo)
     * @param atualizadas            aulas futuras AGENDADA cujo horário/sala foi atualizado a partir do slot
     * @param ignoradas              combinações (horário, data) que já tinham aula
     * @param puladasPorDiaNaoLetivo datas puladas por serem dias não letivos
     */
    public record PlanoAulas(
        List<Aula> novas,
        List<Aula> invalidadas,
        List<Aula> atualizadas,
        int ignoradas,
        int puladasPorDiaNaoLetivo
    ) { }
}
