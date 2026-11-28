package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoFilter;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoRequest;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.application.usecases.periodoletivo.*;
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
@RequestMapping("/periodos-letivos")
@Tag(name = "Períodos Letivos", description = "Gerenciamento de períodos letivos")
public class PeriodoLetivoController {
    private final GetAllPeriodosLetivosUseCase getAllPeriodosLetivosUseCase;
    private final GetPeriodoLetivoByIdUseCase getPeriodoLetivoByIdUseCase;
    private final AddPeriodoLetivoUseCase addPeriodoLetivoUseCase;
    private final UpdatePeriodoLetivoUseCase updatePeriodoLetivoUseCase;
    private final DisablePeriodoLetivoUseCase disablePeriodoLetivoUseCase;
    private final EnablePeriodoLetivoUseCase enablePeriodoLetivoUseCase;
    private final StartPeriodoLetivoUseCase startPeriodoLetivoUseCase;
    private final ClosePeriodoLetivoUseCase closePeriodoLetivoUseCase;

    @GetMapping
    public ResponseEntity<Page<PeriodoLetivoShortResponse>> obterTodos(
        @ParameterObject PeriodoLetivoFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllPeriodosLetivosUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PeriodoLetivoShortResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getPeriodoLetivoByIdUseCase.execute(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PeriodoLetivoShortResponse> salvar(@RequestBody @Valid PeriodoLetivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addPeriodoLetivoUseCase.execute(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid PeriodoLetivoRequest request) {
        updatePeriodoLetivoUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disablePeriodoLetivoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enablePeriodoLetivoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> iniciar(@PathVariable UUID id) {
        startPeriodoLetivoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/encerrar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> encerrar(@PathVariable UUID id) {
        closePeriodoLetivoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
