package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.MatriculaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RN-MAT-10: cancelar enquanto a turma não está ENCERRADA. Libera a vaga e exclui a matrícula dos cálculos;
 * presenças e notas já lançadas são preservadas.
 */
@AllArgsConstructor
@Service
public class CancelMatriculaUseCase {

    static final String MOTIVO_PADRAO = "Cancelada pela administração.";

    private final MatriculaRepository matriculaRepository;
    private final Clock clock;

    @Transactional
    public void execute(UUID id) {
        Matricula matricula = matriculaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));

        if (matricula.getSituacao() == MatriculaSituacao.CANCELADA) {
            return;
        }
        if (matricula.getSituacao().isResultado() || matricula.getTurma().getSituacao() == TurmaSituacao.ENCERRADA) {
            throw new BusinessRuleException("Não é possível cancelar matrícula de turma encerrada.");
        }

        matricula.cancelar(LocalDateTime.now(clock), MOTIVO_PADRAO);
        matriculaRepository.save(matricula);
    }
}
