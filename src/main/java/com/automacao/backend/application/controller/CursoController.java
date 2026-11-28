package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.curso.CursoFilter;
import com.automacao.backend.application.dto.curso.CursoRequest;
import com.automacao.backend.application.dto.curso.CursoShortResponse;
import com.automacao.backend.application.usecases.curso.*;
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
@RequestMapping("/cursos")
@Tag(name = "Cursos", description = "Gerenciamento de cursos")
public class CursoController {
    private final GetAllCursosUseCase getAllCursosUseCase;
    private final GetCursoByIdUseCase getCursoByIdUseCase;
    private final AddCursoUseCase addCursoUseCase;
    private final UpdateCursoUseCase updateCursoUseCase;
    private final DisableCursoUseCase disableCursoUseCase;
    private final EnableCursoUseCase enableCursoUseCase;

    @GetMapping
    public ResponseEntity<Page<CursoShortResponse>> obterTodos(
        @ParameterObject CursoFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllCursosUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CursoShortResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getCursoByIdUseCase.execute(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CursoShortResponse> salvar(@RequestBody @Valid CursoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addCursoUseCase.execute(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid CursoRequest request) {
        updateCursoUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableCursoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enableCursoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
