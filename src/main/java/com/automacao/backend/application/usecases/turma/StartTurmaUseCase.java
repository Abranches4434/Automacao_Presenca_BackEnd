package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class StartTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final MatriculaRepository matriculaRepository;

    @Transactional
    public void execute(UUID id) {
        Turma turma = turmaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        if (turma.getSituacao() != TurmaSituacao.ABERTA) {
            throw new BusinessRuleException(String.format("Apenas turmas na situação ABERTA podem ser iniciadas. Situação atual: %s", turma.getSituacao()));
        }

        // RN-TUR-06 / D-18: iniciar exige ao menos 1 horário ativo e 1 matrícula ativa
        if (horarioAulaRepository.countByTurmaIdAndStatusTrue(id) == 0) {
            throw new BusinessRuleException("A turma deve possuir ao menos um horário de aula cadastrado para ser iniciada.");
        }
        if (!matriculaRepository.existsByTurmaIdAndSituacao(id, MatriculaSituacao.ATIVA)) {
            throw new BusinessRuleException("A turma deve possuir ao menos uma matrícula ativa para ser iniciada.");
        }

        turma.setSituacao(TurmaSituacao.EM_ANDAMENTO);
        turmaRepository.save(turma);
    }
}
