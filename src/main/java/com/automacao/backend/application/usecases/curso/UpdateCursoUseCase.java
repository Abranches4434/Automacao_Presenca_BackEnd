package com.automacao.backend.application.usecases.curso;

import com.automacao.backend.application.dto.curso.CursoRequest;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Curso;
import com.automacao.backend.domain.repository.CursoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateCursoUseCase {
    private final CursoRepository repository;

    @Transactional
    public void execute(UUID id, CursoRequest request) {
        Curso curso = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Curso não encontrado."));

        String codigo = request.codigo().trim().toUpperCase();
        String nome = request.nome().trim();

        if (repository.existsByCodigoAndIdNot(codigo, id)) {
            throw new DataAlreadyRegistered("Já existe outro curso cadastrado com esse código.");
        }
        if (repository.existsByNomeAndIdNot(nome, id)) {
            throw new DataAlreadyRegistered("Já existe outro curso cadastrado com esse nome.");
        }

        curso.setCodigo(codigo);
        curso.setNome(nome);
        curso.setDescricao(request.descricao().trim());
        curso.setDuracaoSemestres(request.duracaoSemestres());
        repository.save(curso);
    }
}
