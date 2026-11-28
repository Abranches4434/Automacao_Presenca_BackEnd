package com.automacao.backend.application.usecases.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.relatorio.HistoricoResponse;
import com.automacao.backend.application.dto.relatorio.HistoricoResponse.ItemHistorico;
import com.automacao.backend.application.dto.relatorio.HistoricoResponse.PeriodoHistorico;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** GET /estudantes/{id}/historico e /me/historico (§8): todas as matrículas encerradas, por período. */
@AllArgsConstructor
@Service
public class GetHistoricoUseCase {

    private static final List<MatriculaSituacao> RESULTADOS = List.of(
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final EstudanteRepository estudanteRepository;
    private final MatriculaRepository matriculaRepository;
    private final CalculoAcademicoService calculoAcademicoService;

    @Transactional(readOnly = true)
    public HistoricoResponse execute(UUID estudanteId) {
        Estudante estudante = estudanteRepository.findById(estudanteId)
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));

        List<Matricula> encerradas = matriculaRepository.findByEstudanteIdAndSituacaoIn(estudanteId, RESULTADOS).stream()
            .sorted(Comparator.comparing((Matricula m) -> m.getTurma().getPeriodoLetivo().getDataInicio())
                .thenComparing(m -> m.getTurma().getDisciplina().getCodigo()))
            .toList();

        Map<PeriodoLetivo, List<ItemHistorico>> porPeriodo = new LinkedHashMap<>();
        int cargaHorariaAprovada = 0;
        for (Matricula m : encerradas) {
            int cargaHoraria = m.getTurma().getDisciplina().getCargaHoraria();
            porPeriodo.computeIfAbsent(m.getTurma().getPeriodoLetivo(), p -> new java.util.ArrayList<>())
                .add(new ItemHistorico(m.getId(), m.getTurma().getDisciplina().getCodigo(), m.getTurma().getDisciplina().getNome(),
                    cargaHoraria, m.getMediaFinal(), m.getFrequenciaFinal(), m.getSituacao()));
            if (m.getSituacao() == MatriculaSituacao.APROVADO) {
                cargaHorariaAprovada += cargaHoraria;
            }
        }

        List<PeriodoHistorico> periodos = porPeriodo.entrySet().stream()
            .map(e -> new PeriodoHistorico(e.getKey().getId(), e.getKey().getNome(), e.getKey().getDataInicio(), List.copyOf(e.getValue())))
            .toList();
        java.math.BigDecimal cr = calculoAcademicoService.coeficienteRendimento(encerradas.stream()
            .map(m -> new CalculoAcademicoService.DisciplinaCursada(m.getMediaFinal(), m.getTurma().getDisciplina().getCargaHoraria()))
            .toList());
        return new HistoricoResponse(EstudanteResumoResponse.fromEntity(estudante), periodos, cargaHorariaAprovada, cr);
    }
}
