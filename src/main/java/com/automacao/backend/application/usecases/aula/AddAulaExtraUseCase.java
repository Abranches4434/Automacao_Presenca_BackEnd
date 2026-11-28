package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AulaExtraRequest;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ConflitoAulaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

/** RN-AUL-05: aula de reposição/extra, sem horário, sem conflito com o professor ou a sala na data. */
@AllArgsConstructor
@Service
public class AddAulaExtraUseCase {

    private final TurmaRepository turmaRepository;
    private final AulaRepository aulaRepository;
    private final ConflitoAulaService conflitoAulaService;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional
    public AulaResponse execute(AulaExtraRequest request) {
        Turma turma = turmaRepository.findById(request.turmaId())
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        turmaAccessPolicy.assertProfessorDaTurma(turma);
        validate(turma, request);

        String sala = request.sala() != null && !request.sala().isBlank() ? request.sala().trim() : null;
        conflitoAulaService.validarConflitos(
            turma.getProfessor().getId(),
            request.data(),
            request.horaInicio(),
            request.horaFim(),
            sala,
            null,
            null
        );

        Aula aula = new Aula();
        aula.setTurma(turma);
        aula.setHorarioAula(null);
        aula.setData(request.data());
        aula.definirHorario(request.horaInicio(), request.horaFim());
        aula.setSala(sala);
        aula.setTipo(request.tipo());
        aula.setStatus(AulaStatus.AGENDADA);
        aula.setConteudo(request.conteudo() != null && !request.conteudo().isBlank() ? request.conteudo().trim() : null);
        aulaRepository.save(aula);

        return AulaResponse.fromEntity(aula);
    }

    private void validate(Turma turma, AulaExtraRequest request) {
        if (request.tipo() == AulaTipo.REGULAR) {
            throw new InvalidDataException("Aulas REGULARES são geradas a partir dos horários; use REPOSICAO ou EXTRA.");
        }
        if (!request.horaFim().isAfter(request.horaInicio())) {
            throw new InvalidDataException("A hora de fim deve ser posterior à hora de início.");
        }
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format(
                "Não é possível criar aulas em turma com situação '%s'.", turma.getSituacao()));
        }
        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        if (request.data().isBefore(periodo.getDataInicio()) || request.data().isAfter(periodo.getDataFim())) {
            throw new BusinessRuleException("A data da aula deve estar dentro do período letivo da turma.");
        }
    }
}
