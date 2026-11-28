package com.automacao.backend.application.usecases.estudante;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class DisableEstudanteUseCase {
    private final EstudanteRepository repository;
    private final MatriculaRepository matriculaRepository;

    @Transactional
    public void execute(UUID id) {
        Estudante estudante = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));

        if (!Boolean.TRUE.equals(estudante.getStatus())) {
            return;
        }

        // RN-DES-02: não desativar estudante com matrícula ATIVA/TRANCADA em turma não encerrada
        if (matriculaRepository.existsByEstudanteIdAndSituacaoInAndTurmaSituacaoIn(
            id, MatriculaSituacao.emCurso(), TurmaSituacao.ativas())) {
            throw new BusinessRuleException("Não é possível desativar um estudante com matrículas em turmas em andamento.");
        }

        estudante.setStatus(false);
        repository.save(estudante);
    }
}
