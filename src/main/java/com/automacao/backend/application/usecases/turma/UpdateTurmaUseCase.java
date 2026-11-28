package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.turma.TurmaUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.HorarioAula;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.ConflitoAulaService;
import com.automacao.backend.domain.service.ConflitoHorarioService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final ProfessorRepository professorRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final ConflitoHorarioService conflitoHorarioService;
    private final ConflitoAulaService conflitoAulaService;
    private final Clock clock;

    @Transactional
    public void execute(UUID id, TurmaUpdateRequest request) {
        // Lock: a checagem de RN-TUR-03 não pode correr em paralelo com uma nova matrícula (RN-MAT-03)
        Turma turma = turmaRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));

        // RN-TUR-05: Turma ENCERRADA ou CANCELADA é somente leitura
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format("Turma com situação '%s' não pode ser alterada.", turma.getSituacao()));
        }

        Professor professor = professorRepository.findById(request.professorId())
            .orElseThrow(() -> new NotFoundException("Professor não encontrado."));
        if (!Boolean.TRUE.equals(professor.getStatus())) {
            throw new BusinessRuleException("O professor informado está inativo.");
        }

        String codigo = request.codigo().trim().toUpperCase();
        if (turmaRepository.existsByDisciplinaIdAndPeriodoLetivoIdAndCodigoAndIdNot(
            turma.getDisciplina().getId(), turma.getPeriodoLetivo().getId(), codigo, id
        )) {
            throw new DataAlreadyRegistered(String.format("Já existe outra turma com o código '%s' para a mesma disciplina e período.", codigo));
        }

        // RN-TUR-03: não reduzir vagas abaixo da ocupação (matrículas ATIVA)
        long ocupadas = matriculaRepository.countByTurmaIdAndSituacao(id, MatriculaSituacao.ATIVA);
        if (request.vagas() < ocupadas) {
            throw new BusinessRuleException(String.format(
                "A turma já tem %d matrículas ativas; o número de vagas não pode ser menor que isso.", ocupadas));
        }

        // RN-TUR-04: trocar o professor exige revalidar os conflitos de horário (RN-HOR-03 / RN-AUL-05)
        if (!professor.getId().equals(turma.getProfessor().getId())) {
            validarAgendaDoNovoProfessor(turma, professor);
        }

        turma.setProfessor(professor);
        turma.setCodigo(codigo);
        turma.setVagas(request.vagas());
        turmaRepository.save(turma);
    }

    private void validarAgendaDoNovoProfessor(Turma turma, Professor professor) {
        for (HorarioAula horario : horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turma.getId())) {
            conflitoHorarioService.validarConflitoProfessor(
                turma.getId(),
                professor.getId(),
                turma.getPeriodoLetivo().getId(),
                horario.getDiaSemana(),
                horario.getHoraInicio(),
                horario.getHoraFim(),
                null
            );
        }

        // Reposições/extras futuras da turma também passam a ser do novo professor
        LocalDate hoje = LocalDate.now(clock);
        for (Aula aula : aulaRepository.findByTurmaIdAndStatusAndDataGreaterThanEqual(turma.getId(), AulaStatus.AGENDADA, hoje)) {
            if (aula.getTipo() == AulaTipo.REGULAR) {
                continue;
            }
            conflitoAulaService.validarConflitos(
                professor.getId(), aula.getData(), aula.getHoraInicio(), aula.getHoraFim(), null, turma.getId(), aula.getId()
            );
        }
    }
}
