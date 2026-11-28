package com.automacao.backend.application.usecases.curso;

import com.automacao.backend.application.dto.curso.CursoRequest;
import com.automacao.backend.application.dto.curso.CursoShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.repository.CursoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddCursoUseCase {
    private final CursoRepository repository;

    @Transactional
    public CursoShortResponse execute(CursoRequest request) {
        String codigo = request.codigo().trim().toUpperCase();
        String nome = request.nome().trim();

        if (repository.existsByCodigo(codigo)) {
            throw new DataAlreadyRegistered("Já existe um curso cadastrado com esse código.");
        }
        if (repository.existsByNome(nome)) {
            throw new DataAlreadyRegistered("Já existe um curso cadastrado com esse nome.");
        }

        Curso curso = new Curso();
        curso.setCodigo(codigo);
        curso.setNome(nome);
        curso.setDescricao(request.descricao().trim());
        curso.setDuracaoSemestres(request.duracaoSemestres());

        repository.save(curso);
        return CursoShortResponse.fromEntity(curso);
    }
}
