package com.automacao.backend.application.usecases.turma;

import com.automacao.backend.application.dto.turma.TurmaRequest;
import com.automacao.backend.application.dto.turma.TurmaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.PeriodoSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.PeriodoLetivoRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final ProfessorRepository professorRepository;

    @Transactional
    public TurmaResponse execute(TurmaRequest request) {
        Disciplina disciplina = disciplinaRepository.findById(request.disciplinaId())
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));
        PeriodoLetivo periodo = periodoLetivoRepository.findById(request.periodoLetivoId())
            .orElseThrow(() -> new NotFoundException("Período letivo não encontrado."));
        Professor professor = professorRepository.findById(request.professorId())
            .orElseThrow(() -> new NotFoundException("Professor não encontrado."));

        // RN-TUR-01: devem existir e estar ativos; período não pode estar encerrado
        if (!Boolean.TRUE.equals(disciplina.getStatus())) {
            throw new BusinessRuleException("A disciplina informada está inativa.");
        }
        if (!Boolean.TRUE.equals(periodo.getStatus()) || periodo.getSituacao() == PeriodoSituacao.ENCERRADO) {
            throw new BusinessRuleException("O período letivo informado está inativo ou já foi encerrado.");
        }
        if (!Boolean.TRUE.equals(professor.getStatus())) {
            throw new BusinessRuleException("O professor informado está inativo.");
        }

        String codigo = request.codigo().trim().toUpperCase();
        // RN-TUR-02: (disciplina, periodo, codigo) único
        if (turmaRepository.existsByDisciplinaIdAndPeriodoLetivoIdAndCodigo(disciplina.getId(), periodo.getId(), codigo)) {
            throw new DataAlreadyRegistered(String.format("Já existe uma turma cadastrada com código '%s' para esta disciplina e período.", codigo));
        }

        Turma turma = new Turma();
        turma.setDisciplina(disciplina);
        turma.setPeriodoLetivo(periodo);
        turma.setProfessor(professor);
        turma.setCodigo(codigo);
        turma.setVagas(request.vagas());
        turma.setSituacao(TurmaSituacao.ABERTA);

        turmaRepository.save(turma);
        return TurmaResponse.fromEntity(turma, 0);
    }
}
