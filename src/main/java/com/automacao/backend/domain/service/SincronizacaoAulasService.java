package com.automacao.backend.domain.service;

import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.DiaNaoLetivo;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.DiaNaoLetivoRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persiste o plano do {@link GeradorAulasService}: geração manual (RN-AUL-01…04) e reconciliação automática
 * após mudanças de horário, período ou calendário (RN-AUL-06 / RN-DNL-01).
 * <p>
 * Aulas invalidadas são <b>removidas</b> quando ainda estão "intocadas" (AGENDADA, sem conteúdo e sem presença),
 * o que permite recriá-las se a mudança for desfeita (ex.: dia não letivo excluído). Se já houver conteúdo ou
 * presença, são <b>canceladas</b> com motivo automático, preservando o registro.
 */
@AllArgsConstructor
@Service
public class SincronizacaoAulasService {

    static final String MOTIVO_CANCELAMENTO_AUTOMATICO =
        "Cancelada automaticamente: a aula deixou de constar na grade (horário, período ou calendário alterado).";

    private final AulaRepository aulaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final DiaNaoLetivoRepository diaNaoLetivoRepository;
    private final PresencaRepository presencaRepository;
    private final GeradorAulasService geradorAulasService;
    private final Clock clock;

    /**
     * Gera as aulas que faltam e reconcilia as futuras.
     *
     * @param aPartirDe primeira data em que novas aulas podem ser criadas (o período é o limite inferior)
     */
    @Transactional
    public ResultadoSincronizacao sincronizar(Turma turma, LocalDate aPartirDe) {
        LocalDate hoje = LocalDate.now(clock);

        List<HorarioAula> horariosAtivos =
            horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId());
        Set<LocalDate> diasNaoLetivos = diaNaoLetivoRepository.findAplicaveisAoPeriodo(turma.getPeriodoLetivo().getId())
            .stream()
            .map(DiaNaoLetivo::getData)
            .collect(Collectors.toSet());
        List<Aula> existentes = aulaRepository.findByTurmaIdAndHorarioAulaIsNotNull(turma.getId());

        GeradorAulasService.PlanoAulas plano =
            geradorAulasService.planejar(turma, horariosAtivos, diasNaoLetivos, existentes, aPartirDe, hoje);

        // Aula com presença lançada nunca é removida (RN-AUL-06: "sem presença"); vira cancelada, preservando o registro
        Set<UUID> comPresenca = plano.invalidadas().isEmpty()
            ? Set.of()
            : presencaRepository.findAulaIdsComPresenca(plano.invalidadas().stream().map(Aula::getId).toList());

        List<Aula> remover = new ArrayList<>();
        int canceladas = 0;
        for (Aula aula : plano.invalidadas()) {
            boolean intocada = (aula.getConteudo() == null || aula.getConteudo().isBlank())
                && !comPresenca.contains(aula.getId());
            if (intocada) {
                remover.add(aula);
            } else {
                aula.cancelar(MOTIVO_CANCELAMENTO_AUTOMATICO);
                canceladas++;
            }
        }

        if (!remover.isEmpty()) {
            aulaRepository.deleteAll(remover);
            // Garante que as remoções vão ao banco antes das inserções (o Hibernate executa INSERT antes de DELETE).
            aulaRepository.flush();
        }
        aulaRepository.saveAll(plano.novas());

        return new ResultadoSincronizacao(
            plano.novas().size(),
            plano.ignoradas(),
            plano.puladasPorDiaNaoLetivo(),
            remover.size(),
            canceladas,
            plano.atualizadas().size()
        );
    }

    /** Reconciliação automática de uma turma — só atua se ela estiver ativa e já tiver aulas geradas. */
    @Transactional
    public void reconciliarSeHouverAulas(Turma turma) {
        if (turma.getSituacao().isAtiva() && aulaRepository.existsByTurmaId(turma.getId())) {
            sincronizar(turma, LocalDate.now(clock));
        }
    }

    /**
     * Reconcilia todas as turmas ativas com aulas geradas no período informado.
     *
     * @param periodoId período afetado; {@code null} = todas as turmas (ex.: dia não letivo global)
     */
    @Transactional
    public void reconciliarTurmasDoPeriodo(UUID periodoId) {
        LocalDate hoje = LocalDate.now(clock);
        for (Turma turma : aulaRepository.findTurmasComAulas(TurmaSituacao.ativas(), periodoId)) {
            sincronizar(turma, hoje);
        }
    }

    /**
     * RN-DNL-01: reconcilia as turmas afetadas por uma mudança no calendário de dias não letivos.
     *
     * @param periodoIds períodos afetados; um elemento {@code null} indica dia não letivo global (afeta todos)
     */
    @Transactional
    public void reconciliarPeriodos(Collection<UUID> periodoIds) {
        if (periodoIds.contains(null)) {
            reconciliarTurmasDoPeriodo(null);
            return;
        }
        for (UUID periodoId : new HashSet<>(periodoIds)) {
            reconciliarTurmasDoPeriodo(periodoId);
        }
    }

    public record ResultadoSincronizacao(
        int criadas,
        int ignoradas,
        int puladasPorDiaNaoLetivo,
        int removidas,
        int canceladas,
        int atualizadas
    ) { }
}
