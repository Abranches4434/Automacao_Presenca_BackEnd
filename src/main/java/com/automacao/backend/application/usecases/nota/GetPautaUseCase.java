package com.automacao.backend.application.usecases.nota;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.nota.PautaResponse;
import com.automacao.backend.application.dto.nota.PautaResponse.ColunaAvaliacao;
import com.automacao.backend.application.dto.nota.PautaResponse.LinhaAluno;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.MediaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.NotaAvaliacao;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * GET /turmas/{id}/pauta — matriz aluno × avaliação com médias parcial e final (§8). Inclui matrículas ATIVA e,
 * após o encerramento, as com resultado (APROVADO/REPROVADO_*).
 */
@AllArgsConstructor
@Service
public class GetPautaUseCase {

    private static final List<MatriculaSituacao> NA_PAUTA = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final TurmaRepository turmaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final MatriculaRepository matriculaRepository;
    private final NotaRepository notaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional(readOnly = true)
    public PautaResponse execute(UUID turmaId) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);

        List<Avaliacao> avaliacoes = avaliacaoRepository.findByTurmaIdOrdenadas(turmaId);
        Map<UUID, Map<UUID, BigDecimal>> notas = notaRepository.findByAvaliacaoTurmaId(turmaId).stream()
            .collect(Collectors.groupingBy(n -> n.getMatricula().getId(),
                Collectors.toMap(n -> n.getAvaliacao().getId(), Nota::getValor)));

        List<LinhaAluno> alunos = matriculaRepository.findByTurmaIdAndSituacaoIn(turmaId, NA_PAUTA).stream()
            .map(m -> linha(m, avaliacoes, notas.getOrDefault(m.getId(), Map.of())))
            .sorted(Comparator.comparing(l -> l.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();

        BigDecimal somaPesos = avaliacoes.stream().map(Avaliacao::getPeso).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PautaResponse(turmaId, somaPesos,
            avaliacoes.stream().map(a -> new ColunaAvaliacao(a.getId(), a.getNome(), a.getPeso(), a.getNotaMaxima())).toList(),
            alunos);
    }

    private LinhaAluno linha(Matricula m, List<Avaliacao> avaliacoes, Map<UUID, BigDecimal> valores) {
        MediaCalculada media = calculoAcademicoService.calcularMedia(avaliacoes.stream()
            .map(a -> new NotaAvaliacao(a.getPeso(), a.getNotaMaxima(), valores.get(a.getId())))
            .toList());
        return new LinhaAluno(m.getId(), EstudanteResumoResponse.fromEntity(m.getEstudante()),
            avaliacoes.stream().map(a -> valores.get(a.getId())).toList(),
            media.mediaParcial(), media.mediaFinal());
    }
}
