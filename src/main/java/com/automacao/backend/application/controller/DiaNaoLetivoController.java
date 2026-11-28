package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoFilter;
import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoRequest;
import com.automacao.backend.application.dto.dianaoletivo.DiaNaoLetivoResponse;
import com.automacao.backend.application.usecases.dianaoletivo.*;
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
@RequestMapping("/dias-nao-letivos")
@Tag(name = "Dias Não Letivos", description = "Calendário acadêmico de feriados, recessos e eventos")
public class DiaNaoLetivoController {

    private final GetAllDiasNaoLetivosUseCase getAllDiasNaoLetivosUseCase;
    private final GetDiaNaoLetivoByIdUseCase getDiaNaoLetivoByIdUseCase;
    private final AddDiaNaoLetivoUseCase addDiaNaoLetivoUseCase;
    private final UpdateDiaNaoLetivoUseCase updateDiaNaoLetivoUseCase;
    private final DeleteDiaNaoLetivoUseCase deleteDiaNaoLetivoUseCase;

    @GetMapping
    public ResponseEntity<Page<DiaNaoLetivoResponse>> obterTodos(
        @ParameterObject DiaNaoLetivoFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllDiasNaoLetivosUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DiaNaoLetivoResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getDiaNaoLetivoByIdUseCase.execute(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DiaNaoLetivoResponse> salvar(@RequestBody @Valid DiaNaoLetivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addDiaNaoLetivoUseCase.execute(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid DiaNaoLetivoRequest request) {
        updateDiaNaoLetivoUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        deleteDiaNaoLetivoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
