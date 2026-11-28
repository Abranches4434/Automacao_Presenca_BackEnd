package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.nota.NotasMatriculaResponse;
import com.automacao.backend.application.usecases.nota.GetNotasByMatriculaUseCase;
import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaRequest;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.usecases.matricula.AddMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.CancelMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.GetAllMatriculasUseCase;
import com.automacao.backend.application.usecases.matricula.GetMatriculaByIdUseCase;
import com.automacao.backend.application.usecases.matricula.LockMatriculaUseCase;
import com.automacao.backend.application.usecases.matricula.UnlockMatriculaUseCase;
import com.automacao.backend.application.usecases.presenca.GetFrequenciaMatriculaUseCase;
import com.automacao.backend.application.dto.presenca.FrequenciaMatriculaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Matrículas (F5). Escrita somente ADMIN (D-05: sem autoatendimento). */
@AllArgsConstructor
@RestController
@RequestMapping("/matriculas")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Matrículas", description = "Inscrição de estudantes em turmas, trancamento e cancelamento")
public class MatriculaController {

    private final GetAllMatriculasUseCase getAllMatriculasUseCase;
    private final GetMatriculaByIdUseCase getMatriculaByIdUseCase;
    private final AddMatriculaUseCase addMatriculaUseCase;
    private final CancelMatriculaUseCase cancelMatriculaUseCase;
    private final LockMatriculaUseCase lockMatriculaUseCase;
    private final UnlockMatriculaUseCase unlockMatriculaUseCase;
    private final GetFrequenciaMatriculaUseCase getFrequenciaMatriculaUseCase;
    private final GetNotasByMatriculaUseCase getNotasByMatriculaUseCase;

    @GetMapping("/{id}/notas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    @Operation(summary = "Notas e médias da matrícula", description = "ADMIN, professor da turma ou o próprio estudante.")
    public ResponseEntity<NotasMatriculaResponse> notas(@PathVariable UUID id) {
        return ResponseEntity.ok(getNotasByMatriculaUseCase.execute(id));
    }

    @GetMapping("/{id}/presencas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    @Operation(summary = "Frequência da matrícula", description = "Linha do tempo de aulas e resumo em minutos. ADMIN, professor da turma ou o próprio estudante.")
    public ResponseEntity<FrequenciaMatriculaResponse> frequencia(@PathVariable UUID id) {
        return ResponseEntity.ok(getFrequenciaMatriculaUseCase.execute(id));
    }

    @GetMapping
    @Operation(summary = "Lista matrículas", description = "Filtros: estudanteId, turmaId, periodoLetivoId, situacao.")
    public ResponseEntity<Page<MatriculaResponse>> obterTodas(
        @ParameterObject MatriculaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllMatriculasUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    @Operation(summary = "Detalha a matrícula", description = "ADMIN, professor da turma ou o próprio estudante.")
    public ResponseEntity<MatriculaResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getMatriculaByIdUseCase.execute(id));
    }

    @PostMapping
    @Operation(summary = "Matricula um estudante em uma turma",
        description = "Valida situação do estudante, prazo, vagas (com lock), duplicidade, disciplina e conflito de horário.")
    public ResponseEntity<MatriculaResponse> matricular(@RequestBody @Valid MatriculaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addMatriculaUseCase.execute(request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancela a matrícula", description = "Libera a vaga; presenças e notas são preservadas.")
    public ResponseEntity<Void> cancelar(@PathVariable UUID id) {
        cancelMatriculaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/trancar")
    public ResponseEntity<Void> trancar(@PathVariable UUID id) {
        lockMatriculaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/destrancar")
    public ResponseEntity<Void> destrancar(@PathVariable UUID id) {
        unlockMatriculaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }
}
