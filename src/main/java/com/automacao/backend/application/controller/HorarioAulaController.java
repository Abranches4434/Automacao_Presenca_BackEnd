package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.horarioaula.HorarioAulaRequest;
import com.automacao.backend.application.usecases.horarioaula.DisableHorarioAulaUseCase;
import com.automacao.backend.application.usecases.horarioaula.UpdateHorarioAulaUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping("/horarios-aula")
@Tag(name = "Horários de Aula", description = "Gerenciamento de horários das turmas")
public class HorarioAulaController {

    private final UpdateHorarioAulaUseCase updateHorarioAulaUseCase;
    private final DisableHorarioAulaUseCase disableHorarioAulaUseCase;

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(
        @PathVariable UUID id,
        @RequestBody @Valid HorarioAulaRequest request
    ) {
        updateHorarioAulaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableHorarioAulaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
