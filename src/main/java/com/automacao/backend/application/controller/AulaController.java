package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.aula.AulaCancelRequest;
import com.automacao.backend.application.dto.aula.AulaExtraRequest;
import com.automacao.backend.application.dto.aula.AulaFilter;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.aula.AulaUpdateRequest;
import com.automacao.backend.application.usecases.aula.AddAulaExtraUseCase;
import com.automacao.backend.application.usecases.aula.CancelAulaUseCase;
import com.automacao.backend.application.usecases.aula.GetAllAulasUseCase;
import com.automacao.backend.application.usecases.aula.GetAulaByIdUseCase;
import com.automacao.backend.application.usecases.aula.UpdateAulaUseCase;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Aulas datadas (F4). A posse (🏫 professor responsável) é verificada nos use cases via {@code TurmaAccessPolicy}.
 * Leitura também liberada ao ESTUDANTE, restrita às turmas em que tem matrícula não cancelada (§4.4).
 */
@AllArgsConstructor
@RestController
@RequestMapping("/aulas")
@PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
@Tag(name = "Aulas", description = "Aulas datadas, reposições/extras, conteúdo e cancelamento")
public class AulaController {

    private final GetAllAulasUseCase getAllAulasUseCase;
    private final GetAulaByIdUseCase getAulaByIdUseCase;
    private final AddAulaExtraUseCase addAulaExtraUseCase;
    private final UpdateAulaUseCase updateAulaUseCase;
    private final CancelAulaUseCase cancelAulaUseCase;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    @Operation(summary = "Lista aulas", description = "Filtros: turmaId, de, ate, status, tipo. Ordenação padrão: data, horaInicio.")
    public ResponseEntity<Page<AulaResponse>> obterTodas(
        @ParameterObject AulaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllAulasUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR') or hasRole('ESTUDANTE')")
    public ResponseEntity<AulaResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getAulaByIdUseCase.execute(id));
    }

    @PostMapping
    @Operation(summary = "Cria aula de reposição ou extra", description = "Sem vínculo com horário; valida conflito de professor e sala na data.")
    public ResponseEntity<AulaResponse> criarExtra(@RequestBody @Valid AulaExtraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addAulaExtraUseCase.execute(request));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Registra o conteúdo ministrado")
    public ResponseEntity<Void> atualizarConteudo(@PathVariable UUID id, @RequestBody @Valid AulaUpdateRequest request) {
        updateAulaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancelar")
    @Operation(summary = "Cancela a aula", description = "Exige motivo. Aula cancelada não entra no cálculo de frequência.")
    public ResponseEntity<Void> cancelar(@PathVariable UUID id, @RequestBody @Valid AulaCancelRequest request) {
        cancelAulaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }
}
