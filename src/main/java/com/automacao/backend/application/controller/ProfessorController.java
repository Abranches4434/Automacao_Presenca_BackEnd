package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.turma.TurmaFilter;
import com.automacao.backend.application.dto.turma.TurmaResponse;
import com.automacao.backend.application.usecases.turma.GetAllTurmasUseCase;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.dto.professor.ProfessorFilter;
import com.automacao.backend.application.infrastructure.security.policy.ProfessorAccessPolicy;
import com.automacao.backend.application.usecases.grade.GetGradeSemanalProfessorUseCase;
import com.automacao.backend.application.dto.professor.ProfessorRequest;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.application.dto.professor.ProfessorUpdateRequest;
import com.automacao.backend.application.usecases.professor.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping("/professores")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Professores", description = "Gerenciamento de professores")
public class ProfessorController {
    private final GetAllProfessoresUseCase getAllProfessoresUseCase;
    private final GetProfessorByIdUseCase getProfessorByIdUseCase;
    private final AddProfessorUseCase addProfessorUseCase;
    private final UpdateProfessorUseCase updateProfessorUseCase;
    private final DisableProfessorUseCase disableProfessorUseCase;
    private final EnableProfessorUseCase enableProfessorUseCase;
    private final GetGradeSemanalProfessorUseCase getGradeSemanalProfessorUseCase;
    private final ProfessorAccessPolicy professorAccessPolicy;
    private final GetAllTurmasUseCase getAllTurmasUseCase;

    @GetMapping("/{id}/turmas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    public ResponseEntity<Page<TurmaResponse>> turmas(
        @PathVariable UUID id,
        @RequestParam(required = false) UUID periodoLetivoId,
        @RequestParam(required = false) TurmaSituacao situacao,
        @ParameterObject Pageable pageable
    ) {
        professorAccessPolicy.assertProprioProfessor(id);
        return ResponseEntity.ok(getAllTurmasUseCase.execute(new TurmaFilter(periodoLetivoId, null, id, situacao, null), pageable));
    }

    @GetMapping("/{id}/grade-semanal")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    public ResponseEntity<GradeSemanalResponse> gradeSemanal(
        @PathVariable UUID id,
        @RequestParam(required = false) UUID periodoLetivoId
    ) {
        professorAccessPolicy.assertProprioProfessor(id);
        return ResponseEntity.ok(getGradeSemanalProfessorUseCase.execute(id, periodoLetivoId));
    }

    @GetMapping
    public ResponseEntity<Page<ProfessorShortResponse>> obterTodos(
        @ParameterObject ProfessorFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllProfessoresUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfessorShortResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getProfessorByIdUseCase.execute(id));
    }

    @PostMapping
    public ResponseEntity<ProfessorShortResponse> salvar(@RequestBody @Valid ProfessorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addProfessorUseCase.execute(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid ProfessorUpdateRequest request) {
        updateProfessorUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableProfessorUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enableProfessorUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
