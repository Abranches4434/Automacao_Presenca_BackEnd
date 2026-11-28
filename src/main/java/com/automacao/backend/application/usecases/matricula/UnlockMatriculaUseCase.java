package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.RegrasMatriculaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** RN-MAT-11 (destrancar): TRANCADA → ATIVA se houver vaga e não houver conflito de horário. */
@AllArgsConstructor
@Service
public class UnlockMatriculaUseCase {

    private final MatriculaRepository matriculaRepository;
    private final TurmaRepository turmaRepository;
    private final RegrasMatriculaService regras;

    @Transactional
    public void execute(UUID id) {
        Matricula matricula = matriculaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));

        if (matricula.getSituacao() == MatriculaSituacao.ATIVA) {
            return;
        }
        if (matricula.getSituacao() != MatriculaSituacao.TRANCADA) {
            throw new BusinessRuleException(String.format(
                "Apenas matrículas TRANCADAS podem ser destrancadas. Situação atual: %s", matricula.getSituacao()));
        }

        // Lock da turma: a vaga liberada no trancamento pode ter sido ocupada (RN-MAT-03)
        Turma turma = turmaRepository.findByIdForUpdate(matricula.getTurma().getId())
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException("A turma não está mais em curso.");
        }

        regras.validarEstudanteApto(matricula.getEstudante());
        regras.validarVaga(turma);
        regras.validarConflitoHorario(matricula.getEstudante().getId(), turma);

        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setTrancadaEm(null);
        matriculaRepository.save(matricula);
    }
}
