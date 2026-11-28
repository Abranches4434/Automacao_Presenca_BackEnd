package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.service.RegrasMatriculaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/** RN-MAT-11 (trancar): ATIVA → TRANCADA até o prazo (D-11); libera a vaga e não gera faltas futuras. */
@AllArgsConstructor
@Service
public class LockMatriculaUseCase {

    private final MatriculaRepository matriculaRepository;
    private final RegrasMatriculaService regras;
    private final Clock clock;

    @Transactional
    public void execute(UUID id) {
        Matricula matricula = matriculaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));

        if (matricula.getSituacao() == MatriculaSituacao.TRANCADA) {
            return;
        }
        if (matricula.getSituacao() != MatriculaSituacao.ATIVA) {
            throw new BusinessRuleException(String.format(
                "Apenas matrículas ATIVAS podem ser trancadas. Situação atual: %s", matricula.getSituacao()));
        }
        if (!matricula.getTurma().getSituacao().isAtiva()) {
            throw new BusinessRuleException("A turma não está mais em curso.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        regras.validarPrazoTrancamento(matricula.getTurma(), agora.toLocalDate());

        matricula.setSituacao(MatriculaSituacao.TRANCADA);
        matricula.setTrancadaEm(agora);
        matriculaRepository.save(matricula);
    }
}
