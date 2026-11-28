package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RN-TUR-07: cancelar a turma cancela as aulas AGENDADA futuras e as matrículas vigentes (ATIVA/TRANCADA),
 * com motivo. Presenças, notas e aulas passadas são preservadas.
 */
@AllArgsConstructor
@Service
public class CancelTurmaUseCase {

    static final String MOTIVO_CANCELAMENTO_AULA = "Turma cancelada.";
    static final String MOTIVO_CANCELAMENTO_MATRICULA = "Turma cancelada.";

    private final TurmaRepository turmaRepository;
    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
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

        LocalDateTime agora = LocalDateTime.now(clock);
        for (Matricula matricula : matriculaRepository.findByTurmaIdAndSituacaoIn(id, MatriculaSituacao.emCurso())) {
            matricula.cancelar(agora, MOTIVO_CANCELAMENTO_MATRICULA);
        }

        turma.setSituacao(TurmaSituacao.CANCELADA);
        turmaRepository.save(turma);
    }
}
