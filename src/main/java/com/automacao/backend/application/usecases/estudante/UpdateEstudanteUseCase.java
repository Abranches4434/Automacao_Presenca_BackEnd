package com.automacao.backend.application.usecases.estudante;

import com.automacao.backend.application.dto.estudante.EstudanteUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.repository.CursoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateEstudanteUseCase {
    private final EstudanteRepository estudanteRepository;
    private final CursoRepository cursoRepository;

    @Transactional
    public void execute(UUID id, EstudanteUpdateRequest request) {
        Estudante estudante = estudanteRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));

        Curso curso = cursoRepository.findById(request.cursoId())
            .orElseThrow(() -> new NotFoundException("Curso não encontrado."));

        if (!Boolean.TRUE.equals(curso.getStatus())) {
            throw new InvalidDataException("Não é possível vincular um curso desativado.");
        }

        estudante.setCurso(curso);
        estudante.setDataIngresso(request.dataIngresso());
        estudanteRepository.save(estudante);
    }
}
