package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoRequest;
import com.automacao.backend.application.dto.avaliacao.AvaliacaoResponse;
import com.automacao.backend.application.dto.nota.NotaLoteRequest;
import com.automacao.backend.application.dto.nota.NotaResponse;
import com.automacao.backend.application.usecases.avaliacao.AddAvaliacaoUseCase;
import com.automacao.backend.application.usecases.avaliacao.DeleteAvaliacaoUseCase;
import com.automacao.backend.application.usecases.avaliacao.GetAvaliacaoByIdUseCase;
import com.automacao.backend.application.usecases.avaliacao.GetAvaliacoesByTurmaUseCase;
import com.automacao.backend.application.usecases.avaliacao.UpdateAvaliacaoUseCase;
import com.automacao.backend.application.usecases.nota.GetNotasByAvaliacaoUseCase;
import com.automacao.backend.application.usecases.nota.LaunchNotasUseCase;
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

/**
 * Avaliações (F7). Escrita: ADMIN ou professor da turma (🏫, verificado no use case).
 * Leitura: também o estudante matriculado na turma.
 */
@AllArgsConstructor
@RestController
@Tag(name = "Avaliações", description = "Instrumentos avaliativos da turma e lançamento de notas")
public class AvaliacaoController {

    private final GetAvaliacoesByTurmaUseCase getAvaliacoesByTurmaUseCase;
    private final GetAvaliacaoByIdUseCase getAvaliacaoByIdUseCase;
    private final AddAvaliacaoUseCase addAvaliacaoUseCase;
    private final UpdateAvaliacaoUseCase updateAvaliacaoUseCase;
    private final DeleteAvaliacaoUseCase deleteAvaliacaoUseCase;
    private final GetNotasByAvaliacaoUseCase getNotasByAvaliacaoUseCase;
    private final LaunchNotasUseCase launchNotasUseCase;

    @GetMapping("/turmas/{turmaId}/avaliacoes")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    public ResponseEntity<List<AvaliacaoResponse>> listar(@PathVariable UUID turmaId) {
        return ResponseEntity.ok(getAvaliacoesByTurmaUseCase.execute(turmaId));
    }

    @PostMapping("/turmas/{turmaId}/avaliacoes")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Cria avaliação", description = "Soma dos pesos da turma ≤ 100; nome único na turma.")
    public ResponseEntity<AvaliacaoResponse> criar(@PathVariable UUID turmaId, @RequestBody @Valid AvaliacaoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addAvaliacaoUseCase.execute(turmaId, request));
    }

    @GetMapping("/avaliacoes/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    public ResponseEntity<AvaliacaoResponse> obter(@PathVariable UUID id) {
        return ResponseEntity.ok(getAvaliacaoByIdUseCase.execute(id));
    }

    @PutMapping("/avaliacoes/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Atualiza avaliação", description = "Com notas lançadas, a nota máxima não pode ficar abaixo da maior nota; auditado.")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid AvaliacaoRequest request) {
        updateAvaliacaoUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/avaliacoes/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Exclui avaliação", description = "Somente sem notas lançadas.")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        deleteAvaliacaoUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/avaliacoes/{id}/notas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    public ResponseEntity<List<NotaResponse>> notas(@PathVariable UUID id) {
        return ResponseEntity.ok(getNotasByAvaliacaoUseCase.execute(id));
    }

    @PutMapping("/avaliacoes/{id}/notas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Lança notas em lote", description = "Upsert por matrícula; 0 ≤ valor ≤ nota máxima; auditado.")
    public ResponseEntity<List<NotaResponse>> lancarNotas(@PathVariable UUID id, @RequestBody @Valid NotaLoteRequest request) {
        return ResponseEntity.ok(launchNotasUseCase.execute(id, request));
    }
}
