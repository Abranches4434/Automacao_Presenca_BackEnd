package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.nota.NotaUpdateRequest;
import com.automacao.backend.application.usecases.nota.UpdateNotaUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping("/notas")
@PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
@Tag(name = "Notas", description = "Edição de notas lançadas")
public class NotaController {

    private final UpdateNotaUseCase updateNotaUseCase;

    @PatchMapping("/{id}")
    @Operation(summary = "Edita uma nota", description = "Professor da turma ou ADMIN; auditado; edição concorrente → 409.")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid NotaUpdateRequest request) {
        updateNotaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }
}
