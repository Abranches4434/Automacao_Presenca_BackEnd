package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaMatriculaResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaMatriculaResponse.AulaFrequencia;
import com.automacao.backend.application.dto.presenca.FrequenciaResumoResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.MatriculaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** GET /matriculas/{id}/presencas e /me/matriculas/{id}/presencas — linha do tempo + resumo (§8). */
@AllArgsConstructor
@Service
public class GetFrequenciaMatriculaUseCase {

    private final MatriculaRepository matriculaRepository;
    private final AulaRepository aulaRepository;
    private final PresencaRepository presencaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final MatriculaAccessPolicy matriculaAccessPolicy;

    @Transactional(readOnly = true)
    public FrequenciaMatriculaResponse execute(UUID matriculaId) {
        Matricula matricula = matriculaRepository.findById(matriculaId)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));
        matriculaAccessPolicy.assertPodeVisualizar(matricula);

        Map<UUID, Presenca> porAula = presencaRepository.findByMatriculaId(matriculaId).stream()
            .collect(Collectors.toMap(p -> p.getAula().getId(), Function.identity()));
        LocalDate dataMatricula = matricula.getMatriculadaEm().toLocalDate();

        List<AulaFrequencia> linhaDoTempo = new ArrayList<>();
        List<RegistroFrequencia> registros = new ArrayList<>();
        for (Aula aula : aulaRepository.findByTurmaIdOrderByDataAscHoraInicioAsc(matricula.getTurma().getId())) {
            Presenca p = porAula.get(aula.getId());
            if (p == null && aula.getData().isBefore(dataMatricula)) {
                continue; // RN-MAT-12: aula anterior à matrícula não faz parte do histórico do aluno
            }
            linhaDoTempo.add(new AulaFrequencia(aula.getId(), aula.getData(), aula.getHoraInicio(), aula.getHoraFim(),
                aula.getDuracaoMinutos(), aula.getStatus(),
                p != null ? p.getSituacao() : null, p != null ? p.getOrigem() : null,
                p != null ? p.getRegistradaEm() : null, p != null ? p.getJustificativa() : null));
            if (p != null && aula.getStatus() == AulaStatus.ENCERRADA) {
                registros.add(new RegistroFrequencia(aula.getDuracaoMinutos(), p.getSituacao()));
            }
        }

        var frequencia = calculoAcademicoService.calcularFrequencia(registros,
            matricula.getTurma().getDisciplina().getCargaHoraria());
        int totalAulas = registros.size();
        int aulasPresentes = (int) registros.stream()
            .filter(r -> r.situacao() == PresencaSituacao.PRESENTE)
            .count();

        return new FrequenciaMatriculaResponse(
            matricula.getId(),
            matricula.getSituacao(),
            EstudanteResumoResponse.fromEntity(matricula.getEstudante()),
            matricula.getTurma().getId(),
            matricula.getTurma().getDisciplina().getNome(),
            FrequenciaResumoResponse.from(frequencia, totalAulas, aulasPresentes),
            linhaDoTempo
        );
    }
}
