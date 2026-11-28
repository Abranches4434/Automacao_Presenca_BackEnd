package com.automacao.backend.application.usecases.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.relatorio.DiarioClasseResponse;
import com.automacao.backend.application.dto.relatorio.DiarioClasseResponse.ColunaAula;
import com.automacao.backend.application.dto.relatorio.DiarioClasseResponse.LinhaAluno;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** GET /turmas/{id}/diario — diário de classe (§8). ADMIN ou professor responsável. */
@AllArgsConstructor
@Service
public class GetDiarioClasseUseCase {

    private static final List<MatriculaSituacao> NO_DIARIO = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.TRANCADA,
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final TurmaRepository turmaRepository;
    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional(readOnly = true)
    public DiarioClasseResponse execute(UUID turmaId) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);

        List<Aula> aulas = aulaRepository.findByTurmaIdOrderByDataAscHoraInicioAsc(turmaId).stream()
            .filter(a -> !a.isCancelada())
            .toList();
        Map<UUID, Map<UUID, Presenca>> presencas = presencaRepository.findByAulaTurmaId(turmaId).stream()
            .collect(Collectors.groupingBy(p -> p.getMatricula().getId(),
                Collectors.toMap(p -> p.getAula().getId(), p -> p)));
        int cargaHoraria = turma.getDisciplina().getCargaHoraria();

        List<LinhaAluno> alunos = matriculaRepository.findByTurmaIdAndSituacaoIn(turmaId, NO_DIARIO).stream()
            .map(m -> linha(m, aulas, presencas.getOrDefault(m.getId(), Map.of()), cargaHoraria))
            .sorted(Comparator.comparing(l -> l.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();

        List<ColunaAula> colunas = aulas.stream()
            .map(a -> new ColunaAula(a.getId(), a.getData(), a.getHoraInicio(), a.getHoraFim(), a.getDuracaoMinutos(),
                a.getStatus(), a.getConteudo()))
            .toList();
        return new DiarioClasseResponse(turmaId, turma.getDisciplina().getNome(), colunas, alunos);
    }

    private LinhaAluno linha(Matricula m, List<Aula> aulas, Map<UUID, Presenca> porAula, int cargaHoraria) {
        List<String> marcas = new ArrayList<>(aulas.size());
        List<RegistroFrequencia> registros = new ArrayList<>();
        for (Aula aula : aulas) {
            Presenca p = porAula.get(aula.getId());
            marcas.add(p == null ? null : marca(p.getSituacao()));
            if (p != null && aula.getStatus() == AulaStatus.ENCERRADA) {
                registros.add(new RegistroFrequencia(aula.getDuracaoMinutos(), p.getSituacao()));
            }
        }
        FrequenciaCalculada f = calculoAcademicoService.calcularFrequencia(registros, cargaHoraria);
        return new LinhaAluno(m.getId(), EstudanteResumoResponse.fromEntity(m.getEstudante()), m.getSituacao(), marcas,
            f.minutosPresentes(), f.minutosDeFalta(), f.frequenciaParcial());
    }

    private String marca(PresencaSituacao situacao) {
        return switch (situacao) {
            case PRESENTE -> "P";
            case AUSENTE -> "F";
            case JUSTIFICADA -> "J";
        };
    }
}
