package com.automacao.backend.application.usecases.matricula;

import com.automacao.backend.application.dto.matricula.MatriculaRequest;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.RegrasMatriculaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * RN-MAT-01…07. A checagem de vagas e a inserção acontecem sob lock pessimista da turma (RN-MAT-03),
 * então duas matrículas concorrentes na última vaga não passam juntas. O índice único parcial da V7
 * garante RN-MAT-04 mesmo sob concorrência.
 */
@AllArgsConstructor
@Service
public class AddMatriculaUseCase {

    private final MatriculaRepository matriculaRepository;
    private final TurmaRepository turmaRepository;
    private final EstudanteRepository estudanteRepository;
    private final RegrasMatriculaService regras;
    private final Clock clock;

    @Transactional
    public MatriculaResponse execute(MatriculaRequest request) {
        Turma turma = turmaRepository.findByIdForUpdate(request.turmaId())
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        Estudante estudante = estudanteRepository.findById(request.estudanteId())
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));

        LocalDateTime agora = LocalDateTime.now(clock);
        validate(estudante, turma, agora.toLocalDate(), request.isExtracurricular());

        Matricula matricula = new Matricula();
        matricula.setEstudante(estudante);
        matricula.setTurma(turma);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        matricula.setMatriculadaEm(agora);
        matricula.setExtracurricular(request.isExtracurricular());
        matriculaRepository.save(matricula);

        return MatriculaResponse.fromEntity(matricula);
    }

    private void validate(Estudante estudante, Turma turma, LocalDate hoje, boolean extracurricular) {
        regras.validarEstudanteApto(estudante);                                  // RN-MAT-01
        regras.validarPrazoMatricula(turma, hoje);                                // RN-MAT-02
        if (matriculaRepository.existsByEstudanteIdAndTurmaIdAndSituacaoNot(      // RN-MAT-04
            estudante.getId(), turma.getId(), MatriculaSituacao.CANCELADA)) {
            throw new DataAlreadyRegistered("O estudante já possui matrícula nesta turma.");
        }
        regras.validarDisciplina(estudante.getId(), turma);                       // RN-MAT-06 / 07
        regras.validarVaga(turma);                                                // RN-MAT-03
        regras.validarConflitoHorario(estudante.getId(), turma);                  // RN-MAT-05
        regras.validarPreRequisitos(estudante.getId(), turma);                    // RN-MAT-08
        regras.validarMatriz(estudante, turma, extracurricular);                  // RN-MAT-09
    }
}
