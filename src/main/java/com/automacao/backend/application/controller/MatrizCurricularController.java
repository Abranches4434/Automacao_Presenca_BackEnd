package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.dto.matriz.MatrizItemRequest;
import com.automacao.backend.application.dto.matriz.MatrizItemResponse;
import com.automacao.backend.application.dto.matriz.MatrizItemUpdateRequest;
import com.automacao.backend.application.dto.matriz.PreRequisitoRequest;
import com.automacao.backend.application.usecases.matriz.AddMatrizItemUseCase;
import com.automacao.backend.application.usecases.matriz.AddPreRequisitoUseCase;
import com.automacao.backend.application.usecases.matriz.GetMatrizByCursoUseCase;
import com.automacao.backend.application.usecases.matriz.GetPreRequisitosUseCase;
import com.automacao.backend.application.usecases.matriz.RemoveMatrizItemUseCase;
import com.automacao.backend.application.usecases.matriz.RemovePreRequisitoUseCase;
import com.automacao.backend.application.usecases.matriz.UpdateMatrizItemUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Matriz curricular e pré-requisitos (F9 / §7.5). ADMIN escreve; qualquer usuário autenticado lê. */
@AllArgsConstructor
@RestController
@Tag(name = "Matriz curricular", description = "Disciplinas de cada curso e pré-requisitos entre disciplinas")
public class MatrizCurricularController {

    private final GetMatrizByCursoUseCase getMatrizByCursoUseCase;
    private final AddMatrizItemUseCase addMatrizItemUseCase;
    private final UpdateMatrizItemUseCase updateMatrizItemUseCase;
    private final RemoveMatrizItemUseCase removeMatrizItemUseCase;
    private final GetPreRequisitosUseCase getPreRequisitosUseCase;
    private final AddPreRequisitoUseCase addPreRequisitoUseCase;
    private final RemovePreRequisitoUseCase removePreRequisitoUseCase;

    @GetMapping("/cursos/{cursoId}/matriz")
    public ResponseEntity<List<MatrizItemResponse>> matriz(@PathVariable UUID cursoId) {
        return ResponseEntity.ok(getMatrizByCursoUseCase.execute(cursoId));
    }

    @PostMapping("/cursos/{cursoId}/matriz")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Inclui disciplina na matriz do curso", description = "Período sugerido ≤ duração do curso.")
    public ResponseEntity<MatrizItemResponse> incluir(@PathVariable UUID cursoId, @RequestBody @Valid MatrizItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addMatrizItemUseCase.execute(cursoId, request));
    }

    @PutMapping("/matriz/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid MatrizItemUpdateRequest request) {
        updateMatrizItemUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/matriz/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        removeMatrizItemUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/disciplinas/{id}/pre-requisitos")
    public ResponseEntity<List<DisciplinaShortResponse>> preRequisitos(@PathVariable UUID id) {
        return ResponseEntity.ok(getPreRequisitosUseCase.execute(id));
    }

    @PostMapping("/disciplinas/{id}/pre-requisitos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Adiciona pré-requisito", description = "Rejeita autorreferência e ciclos (A → B → A).")
    public ResponseEntity<DisciplinaShortResponse> adicionarPreRequisito(@PathVariable UUID id, @RequestBody @Valid PreRequisitoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addPreRequisitoUseCase.execute(id, request));
    }

    @DeleteMapping("/disciplinas/{id}/pre-requisitos/{preRequisitoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removerPreRequisito(@PathVariable UUID id, @PathVariable UUID preRequisitoId) {
        removePreRequisitoUseCase.execute(id, preRequisitoId);
        return ResponseEntity.noContent().build();
    }
}
