package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaResumoResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaTurmaResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaTurmaResponse.FrequenciaAluno;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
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
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** GET /turmas/{id}/frequencia — frequência parcial por matrícula ATIVA e alerta de risco (RN-PRE-14). */
@AllArgsConstructor
@Service
public class GetFrequenciaTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final AulaRepository aulaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AcademicoProperties academicoProperties;

    @Transactional(readOnly = true)
    public FrequenciaTurmaResponse execute(UUID turmaId) {
        Turma turma = turmaRepository.findById(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);

        int cargaHoraria = turma.getDisciplina().getCargaHoraria();
        Map<UUID, List<RegistroFrequencia>> registrosPorMatricula = presencaRepository.findByAulaTurmaId(turmaId).stream()
            .filter(p -> p.getAula().getStatus() == AulaStatus.ENCERRADA)
            .collect(Collectors.groupingBy(p -> p.getMatricula().getId(),
                Collectors.mapping(this::registro, Collectors.toList())));

        List<FrequenciaAluno> alunos = matriculaRepository.findByTurmaIdAndSituacao(turmaId, MatriculaSituacao.ATIVA).stream()
            .map(m -> aluno(m, registrosPorMatricula.getOrDefault(m.getId(), List.of()), cargaHoraria))
            .sorted(Comparator.comparing(a -> a.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();

        int aulasEncerradas = (int) aulaRepository.findByTurmaIdOrderByDataAscHoraInicioAsc(turmaId).stream()
            .filter(a -> a.getStatus() == AulaStatus.ENCERRADA)
            .count();

        return new FrequenciaTurmaResponse(turmaId, cargaHoraria, academicoProperties.getFrequenciaMinima(), aulasEncerradas, alunos);
    }

    private RegistroFrequencia registro(Presenca p) {
        return new RegistroFrequencia(p.getAula().getDuracaoMinutos(), p.getSituacao());
    }

    private FrequenciaAluno aluno(Matricula m, List<RegistroFrequencia> registros, int cargaHoraria) {
        int totalAulas = registros.size();
        int aulasPresentes = (int) registros.stream()
            .filter(r -> r.situacao() == PresencaSituacao.PRESENTE)
            .count();
        return new FrequenciaAluno(m.getId(), EstudanteResumoResponse.fromEntity(m.getEstudante()),
            FrequenciaResumoResponse.from(
                calculoAcademicoService.calcularFrequencia(registros, cargaHoraria), totalAulas, aulasPresentes));
    }
}
