package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

/**
 * RN-TUR-07: cancelar a turma cancela as aulas AGENDADA futuras (presenças/aulas passadas são preservadas).
 * O cancelamento das matrículas ATIVA entra com a Matrícula (F5).
 */
@AllArgsConstructor
@Service
public class CancelTurmaUseCase {

    static final String MOTIVO_CANCELAMENTO_AULA = "Turma cancelada.";

    private final TurmaRepository turmaRepository;
    private final AulaRepository aulaRepository;
    private final Clock clock;

    @Transactional
    public void execute(UUID id) {
        Turma turma = turmaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        if (turma.getSituacao() == TurmaSituacao.ENCERRADA) {
            throw new BusinessRuleException("Não é possível cancelar uma turma que já foi encerrada.");
        }
        if (turma.getSituacao() == TurmaSituacao.CANCELADA) {
            return;
        }

        LocalDate hoje = LocalDate.now(clock);
        for (Aula aula : aulaRepository.findByTurmaIdAndStatusAndDataGreaterThanEqual(id, AulaStatus.AGENDADA, hoje)) {
            aula.cancelar(MOTIVO_CANCELAMENTO_AULA);
        }

        turma.setSituacao(TurmaSituacao.CANCELADA);
        turmaRepository.save(turma);
    }
}
