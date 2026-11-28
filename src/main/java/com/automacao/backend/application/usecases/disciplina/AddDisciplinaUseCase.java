package com.automacao.backend.application.usecases.disciplina;

import com.automacao.backend.application.dto.disciplina.DisciplinaRequest;
import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddDisciplinaUseCase {
    private final DisciplinaRepository repository;

    @Transactional
    public DisciplinaShortResponse execute(DisciplinaRequest request) {
        String codigo = request.codigo().trim().toUpperCase();
        if (repository.existsByCodigo(codigo)) {
            throw new DataAlreadyRegistered("Já existe uma disciplina cadastrada com esse código.");
        }

        Disciplina disciplina = new Disciplina();
        disciplina.setCodigo(codigo);
        disciplina.setNome(request.nome().trim());
        disciplina.setEmenta(request.ementa() != null ? request.ementa().trim() : null);
        disciplina.setCargaHoraria(request.cargaHoraria());

        repository.save(disciplina);
        return DisciplinaShortResponse.fromEntity(disciplina);
    }
}
