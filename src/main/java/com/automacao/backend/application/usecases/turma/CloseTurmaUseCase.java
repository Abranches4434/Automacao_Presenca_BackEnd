package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.fechamento.EncerrarTurmaRequest;
import com.automacao.backend.application.dto.fechamento.FechamentoTurmaResponse;
import com.automacao.backend.application.dto.fechamento.FechamentoTurmaResponse.ResultadoAluno;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ChamadaService;
import com.automacao.backend.domain.service.FechamentoTurmaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * POST /turmas/{id}/encerrar — fechamento da turma (§6.8):
 * <ol>
 *   <li>pré-condições: EM_ANDAMENTO, soma dos pesos = 100 e nenhuma aula já ocorrida sem chamada encerrada
 *       (ou {@code forcar=true}, só ADMIN);</li>
 *   <li>aulas pendentes encerradas (com falta automática) e aulas futuras agendadas canceladas;</li>
 *   <li>cálculo de média final, frequência final e resultado de cada matrícula ATIVA;</li>
 *   <li>turma travada (ENCERRADA) e fechamento auditado.</li>
 * </ol>
 */
@AllArgsConstructor
@Service
public class CloseTurmaUseCase {

    static final String MOTIVO_AULA_FUTURA = "Turma encerrada antes da data da aula.";
    private static final BigDecimal CEM = new BigDecimal("100");

    private final TurmaRepository turmaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final AulaRepository aulaRepository;
    private final ChamadaService chamadaService;
    private final FechamentoTurmaService fechamentoTurmaService;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Transactional
    public FechamentoTurmaResponse execute(UUID turmaId, EncerrarTurmaRequest request) {
        Turma turma = turmaRepository.findByIdForUpdate(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);

        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDate hoje = agora.toLocalDate();
        boolean forcar = request != null && Boolean.TRUE.equals(request.forcar());

        // 1. Pré-condições
        if (turma.getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException(String.format(
                "Apenas turmas EM_ANDAMENTO podem ser encerradas. Situação atual: %s", turma.getSituacao()));
        }
        BigDecimal somaPesos = avaliacaoRepository.somaPesos(turmaId, null);
        if (somaPesos.compareTo(CEM) != 0) {
            throw new BusinessRuleException(String.format(
                "A soma dos pesos das avaliações deve ser 100%% para encerrar a turma (atual: %s%%).",
                somaPesos.stripTrailingZeros().toPlainString()));
        }
        List<Aula> pendentes = aulaRepository.findByTurmaIdAndStatusInAndDataLessThanEqual(
            turmaId, List.of(AulaStatus.AGENDADA, AulaStatus.CHAMADA_ABERTA), hoje);
        if (!pendentes.isEmpty()) {
            if (!forcar) {
                throw new BusinessRuleException(String.format(
                    "Existem %d aula(s) já ocorrida(s) sem chamada encerrada. Encerre ou cancele essas aulas, "
                        + "ou peça ao administrador para encerrar com forcar=true.", pendentes.size()));
            }
            if (!currentUser.isAdmin()) {
                throw new ForbiddenOperationException("Apenas o administrador pode forçar o encerramento da turma.");
            }
        }

        // 2. Fecha chamadas pendentes e cancela o que ainda não aconteceu
        pendentes.forEach(chamadaService::encerrar);
        for (Aula futura : aulaRepository.findByTurmaIdAndStatusAndDataGreaterThanEqual(turmaId, AulaStatus.AGENDADA, hoje.plusDays(1))) {
            futura.cancelar(MOTIVO_AULA_FUTURA);
        }

        // 3–4. Resultado de cada matrícula
        List<Matricula> matriculas = fechamentoTurmaService.aplicarResultados(turma);

        // 5. Trava a turma
        turma.setSituacao(TurmaSituacao.ENCERRADA);
        turma.setEncerradaEm(agora);
        turmaRepository.save(turma);

        long aprovados = contar(matriculas, MatriculaSituacao.APROVADO);
        long reprovadosNota = contar(matriculas, MatriculaSituacao.REPROVADO_NOTA);
        long reprovadosFalta = contar(matriculas, MatriculaSituacao.REPROVADO_FALTA);

        // 6. Auditoria
        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("aprovados", aprovados);
        resumo.put("reprovadosNota", reprovadosNota);
        resumo.put("reprovadosFalta", reprovadosFalta);
        resumo.put("forcado", forcar && !pendentes.isEmpty());
        resumo.put("aulasEncerradasNoFechamento", pendentes.size());
        auditoriaService.registrar("Turma", turmaId, AcaoAuditoria.ENCERRAMENTO, Map.of("situacao", TurmaSituacao.EM_ANDAMENTO), resumo);

        List<ResultadoAluno> resultados = matriculas.stream()
            .map(m -> new ResultadoAluno(m.getId(), EstudanteResumoResponse.fromEntity(m.getEstudante()),
                m.getMediaFinal(), m.getFrequenciaFinal(), m.getSituacao()))
            .sorted(Comparator.comparing(r -> r.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();
        return new FechamentoTurmaResponse(turmaId, agora, resultados, aprovados, reprovadosNota, reprovadosFalta);
    }

    private long contar(List<Matricula> matriculas, MatriculaSituacao situacao) {
        return matriculas.stream().filter(m -> m.getSituacao() == situacao).count();
    }
}
