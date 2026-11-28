package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.disciplina.DisciplinaFilter;
import com.automacao.backend.application.dto.disciplina.DisciplinaRequest;
import com.automacao.backend.application.dto.disciplina.DisciplinaShortResponse;
import com.automacao.backend.application.usecases.disciplina.*;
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
@RequestMapping("/disciplinas")
@Tag(name = "Disciplinas", description = "Gerenciamento de disciplinas")
public class DisciplinaController {
    private final GetAllDisciplinasUseCase getAllDisciplinasUseCase;
    private final GetDisciplinaByIdUseCase getDisciplinaByIdUseCase;
    private final AddDisciplinaUseCase addDisciplinaUseCase;
    private final UpdateDisciplinaUseCase updateDisciplinaUseCase;
    private final DisableDisciplinaUseCase disableDisciplinaUseCase;
    private final EnableDisciplinaUseCase enableDisciplinaUseCase;

    @GetMapping
    public ResponseEntity<Page<DisciplinaShortResponse>> obterTodos(
        @ParameterObject DisciplinaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllDisciplinasUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisciplinaShortResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getDisciplinaByIdUseCase.execute(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DisciplinaShortResponse> salvar(@RequestBody @Valid DisciplinaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addDisciplinaUseCase.execute(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid DisciplinaRequest request) {
        updateDisciplinaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableDisciplinaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enableDisciplinaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
