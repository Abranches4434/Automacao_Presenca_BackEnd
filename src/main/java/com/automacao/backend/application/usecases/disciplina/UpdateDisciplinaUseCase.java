package com.automacao.backend.application.usecases.disciplina;

import com.automacao.backend.application.dto.disciplina.DisciplinaRequest;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateDisciplinaUseCase {
    private final DisciplinaRepository repository;

    @Transactional
    public void execute(UUID id, DisciplinaRequest request) {
        Disciplina disciplina = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));

        String codigo = request.codigo().trim().toUpperCase();
        if (repository.existsByCodigoAndIdNot(codigo, id)) {
            throw new DataAlreadyRegistered("Já existe outra disciplina cadastrada com esse código.");
        }

        disciplina.setCodigo(codigo);
        disciplina.setNome(request.nome().trim());
        disciplina.setEmenta(request.ementa() != null ? request.ementa().trim() : null);
        disciplina.setCargaHoraria(request.cargaHoraria());
        repository.save(disciplina);
    }
}
