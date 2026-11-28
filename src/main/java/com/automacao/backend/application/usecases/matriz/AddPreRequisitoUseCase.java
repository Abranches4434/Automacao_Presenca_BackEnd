package com.automacao.backend.application.usecases.matriz;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.dto.matriz.PreRequisitoRequest;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.PreRequisito;
import com.automacao.backend.domain.repository.DisciplinaRepository;
import com.automacao.backend.domain.repository.PreRequisitoRepository;
import com.automacao.backend.domain.service.GrafoPreRequisitos;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** POST /disciplinas/{id}/pre-requisitos — RN-PRQ-01: sem autorreferência e sem ciclos (A → B → A). */
@AllArgsConstructor
@Service
public class AddPreRequisitoUseCase {

    private final DisciplinaRepository disciplinaRepository;
    private final PreRequisitoRepository preRequisitoRepository;

    @Transactional
    public DisciplinaShortResponse execute(UUID disciplinaId, PreRequisitoRequest request) {
        Disciplina disciplina = disciplinaRepository.findById(disciplinaId)
            .orElseThrow(() -> new NotFoundException("Disciplina não encontrada."));
        Disciplina preRequisito = disciplinaRepository.findById(request.preRequisitoId())
            .orElseThrow(() -> new NotFoundException("Disciplina de pré-requisito não encontrada."));

        if (preRequisitoRepository.existsByDisciplinaIdAndPreRequisitoId(disciplinaId, preRequisito.getId())) {
            throw new DataAlreadyRegistered("Este pré-requisito já está cadastrado para a disciplina.");
        }
        GrafoPreRequisitos grafo = new GrafoPreRequisitos(preRequisitoRepository.findArestas().stream()
            .map(a -> new GrafoPreRequisitos.Aresta(a.getDisciplinaId(), a.getPreRequisitoId()))
            .toList());
        if (grafo.criariaCiclo(disciplinaId, preRequisito.getId())) {
            throw new BusinessRuleException(String.format(
                "%s não pode ser pré-requisito de %s: isso criaria um ciclo de pré-requisitos.",
                preRequisito.getCodigo(), disciplina.getCodigo()));
        }

        PreRequisito relacao = new PreRequisito();
        relacao.setDisciplina(disciplina);
        relacao.setPreRequisito(preRequisito);
        preRequisitoRepository.save(relacao);
        return DisciplinaShortResponse.fromEntity(preRequisito);
    }
}
