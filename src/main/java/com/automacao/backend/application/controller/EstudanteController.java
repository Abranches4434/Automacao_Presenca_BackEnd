package com.automacao.backend.application.controller;

import com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase;
import com.automacao.backend.application.dto.relatorio.BoletimResponse;
import com.automacao.backend.application.dto.relatorio.HistoricoResponse;
import com.automacao.backend.application.usecases.relatorio.GetBoletimUseCase;
import com.automacao.backend.application.usecases.relatorio.GetHistoricoUseCase;
import com.automacao.backend.application.dto.estudante.EstudanteFilter;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.usecases.grade.GetGradeSemanalEstudanteUseCase;
import com.automacao.backend.application.dto.estudante.EstudanteRequest;
import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.application.dto.estudante.EstudanteUpdateRequest;
import com.automacao.backend.application.dto.estudante.SituacaoEstudanteRequest;
import com.automacao.backend.application.infrastructure.security.policy.EstudanteAccessPolicy;
import com.automacao.backend.application.usecases.estudante.*;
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
@RequestMapping("/estudantes")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Estudantes", description = "Gerenciamento de estudantes")
public class EstudanteController {
    private final GetAllEstudantesUseCase getAllEstudantesUseCase;
    private final GetEstudanteByIdUseCase getEstudanteByIdUseCase;
    private final AddEstudanteUseCase addEstudanteUseCase;
    private final UpdateEstudanteUseCase updateEstudanteUseCase;
    private final ChangeSituacaoEstudanteUseCase changeSituacaoEstudanteUseCase;
    private final DisableEstudanteUseCase disableEstudanteUseCase;
    private final EnableEstudanteUseCase enableEstudanteUseCase;
    private final EstudanteAccessPolicy estudanteAccessPolicy;
    private final GetGradeSemanalEstudanteUseCase getGradeSemanalEstudanteUseCase;
    private final GetBoletimUseCase getBoletimUseCase;
    private final GetHistoricoUseCase getHistoricoUseCase;
    private final ExportarRelatoriosUseCase exportarRelatoriosUseCase;

    @GetMapping("/{id}/boletim/exportar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ESTUDANTE')")
    public ResponseEntity<byte[]> exportarBoletim(
        @PathVariable UUID id,
        @RequestParam(required = false) UUID periodoLetivoId,
        @RequestParam(defaultValue = "PDF") ExportarRelatoriosUseCase.Formato formato
    ) {
        estudanteAccessPolicy.assertProprioEstudante(id);
        return ArquivoResponse.de(exportarRelatoriosUseCase.boletim(id, periodoLetivoId, formato));
    }

    @GetMapping("/{id}/boletim")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ESTUDANTE')")
    public ResponseEntity<BoletimResponse> boletim(@PathVariable UUID id, @RequestParam(required = false) UUID periodoLetivoId) {
        estudanteAccessPolicy.assertProprioEstudante(id);
        return ResponseEntity.ok(getBoletimUseCase.execute(id, periodoLetivoId));
    }

    @GetMapping("/{id}/historico")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ESTUDANTE')")
    public ResponseEntity<HistoricoResponse> historico(@PathVariable UUID id) {
        estudanteAccessPolicy.assertProprioEstudante(id);
        return ResponseEntity.ok(getHistoricoUseCase.execute(id));
    }

    @GetMapping("/{id}/grade-semanal")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ESTUDANTE')")
    public ResponseEntity<GradeSemanalResponse> gradeSemanal(
        @PathVariable UUID id,
        @RequestParam(required = false) UUID periodoLetivoId
    ) {
        estudanteAccessPolicy.assertProprioEstudante(id);
        return ResponseEntity.ok(getGradeSemanalEstudanteUseCase.execute(id, periodoLetivoId));
    }

    @GetMapping
    public ResponseEntity<Page<EstudanteShortResponse>> obterTodos(
        @ParameterObject EstudanteFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllEstudantesUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ESTUDANTE')")
    public ResponseEntity<EstudanteShortResponse> obterPorId(@PathVariable UUID id) {
        estudanteAccessPolicy.assertProprioEstudante(id);
        return ResponseEntity.ok(getEstudanteByIdUseCase.execute(id));
    }

    @PostMapping
    public ResponseEntity<EstudanteShortResponse> salvar(@RequestBody @Valid EstudanteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addEstudanteUseCase.execute(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid EstudanteUpdateRequest request) {
        updateEstudanteUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/situacao")
    public ResponseEntity<Void> alterarSituacao(@PathVariable UUID id, @RequestBody @Valid SituacaoEstudanteRequest request) {
        changeSituacaoEstudanteUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableEstudanteUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enableEstudanteUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
