package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.presenca.PresencaUpdateRequest;
import com.automacao.backend.application.usecases.presenca.UpdatePresencaUseCase;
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
@RequestMapping("/presencas")
@PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
@Tag(name = "Presenças", description = "Ajuste e justificativa de presenças")
public class PresencaController {

    private final UpdatePresencaUseCase updatePresencaUseCase;

    @PatchMapping("/{id}")
    @Operation(summary = "Ajusta ou justifica uma presença", description = "Professor da turma ou ADMIN; auditado.")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid PresencaUpdateRequest request) {
        updatePresencaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }
}
