package com.automacao.backend.application.usecases.avaliacao;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaConsultaPolicy;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** GET /turmas/{turmaId}/avaliacoes — ADMIN, professor da turma ou estudante matriculado. */
@AllArgsConstructor
@Service
public class GetAvaliacoesByTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final MatriculaRepository matriculaRepository;
    private final TurmaConsultaPolicy turmaConsultaPolicy;

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> execute(UUID turmaId) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaConsultaPolicy.assertPodeConsultar(turma);

        Map<UUID, Long> notasPorAvaliacao = notaRepository.findByAvaliacaoTurmaId(turmaId).stream()
            .collect(Collectors.groupingBy(n -> n.getAvaliacao().getId(), Collectors.counting()));
        long matriculas = matriculaRepository.countByTurmaIdAndSituacao(turmaId, MatriculaSituacao.ATIVA);

        return avaliacaoRepository.findByTurmaIdOrdenadas(turmaId).stream()
            .map(a -> AvaliacaoResponse.fromEntity(a, notasPorAvaliacao.getOrDefault(a.getId(), 0L), matriculas))
            .toList();
    }
}
