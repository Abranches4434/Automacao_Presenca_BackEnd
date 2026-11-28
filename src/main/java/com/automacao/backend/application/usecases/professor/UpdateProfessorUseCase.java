package com.automacao.backend.application.usecases.professor;

import com.automacao.backend.application.dto.professor.ProfessorUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Professor;
import com.automacao.backend.domain.repository.ProfessorRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateProfessorUseCase {
    private final ProfessorRepository professorRepository;

    @Transactional
    public void execute(UUID id, ProfessorUpdateRequest request) {
        Professor professor = professorRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Professor não encontrado."));

        String registro = request.registro().trim();
        if (professorRepository.existsByRegistroAndIdNot(registro, id)) {
            throw new DataAlreadyRegistered("Já existe outro professor cadastrado com esse registro.");
        }

        professor.setRegistro(registro);
        professor.setDepartamento(request.departamento().trim());
        professor.setTitulacao(request.titulacao());
        professor.setDataContratacao(request.dataContratacao());
        professorRepository.save(professor);
    }
}
