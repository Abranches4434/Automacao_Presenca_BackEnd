package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.fechamento.ReabrirTurmaRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * POST /turmas/{id}/reabrir (somente ADMIN, com motivo — §6.8): volta a EM_ANDAMENTO, zera os resultados das
 * matrículas (voltam a ATIVA) e audita o estado anterior. Aulas canceladas no fechamento não são recriadas.
 */
@AllArgsConstructor
@Service
public class ReopenTurmaUseCase {

    private static final List<MatriculaSituacao> RESULTADOS = List.of(
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final TurmaRepository turmaRepository;
    private final MatriculaRepository matriculaRepository;
    private final AuditoriaService auditoriaService;

    @Transactional
    public void execute(UUID turmaId, ReabrirTurmaRequest request) {
        Turma turma = turmaRepository.findByIdForUpdate(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        if (turma.getSituacao() != TurmaSituacao.ENCERRADA) {
            throw new BusinessRuleException("Somente turmas encerradas podem ser reabertas.");
        }
        if (turma.getPeriodoLetivo().getSituacao() == PeriodoSituacao.ENCERRADO) {
            throw new BusinessRuleException("O período letivo da turma já foi encerrado.");
        }

        List<Matricula> comResultado = matriculaRepository.findByTurmaIdAndSituacaoIn(turmaId, RESULTADOS);
        Map<String, Long> resultadosAnteriores = comResultado.stream()
            .collect(Collectors.groupingBy(m -> m.getSituacao().name(), Collectors.counting()));
        for (Matricula m : comResultado) {
            m.setSituacao(MatriculaSituacao.ATIVA);
            m.setMediaFinal(null);
            m.setFrequenciaFinal(null);
        }
        matriculaRepository.saveAll(comResultado);

        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
        turma.setEncerradaEm(null);
        turmaRepository.save(turma);

        Map<String, Object> antes = new LinkedHashMap<>();
        antes.put("situacao", TurmaSituacao.ENCERRADA);
        antes.put("resultados", resultadosAnteriores);
        Map<String, Object> depois = new LinkedHashMap<>();
        depois.put("situacao", TurmaSituacao.EM_ANDAMENTO);
        depois.put("motivo", request.motivo().trim());
        auditoriaService.registrar("Turma", turmaId, AcaoAuditoria.REABERTURA, antes, depois);
    }
}
