package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.aula.AbrirChamadaRequest;
import com.automacao.backend.application.dto.aula.AbrirChamadaResponse;
import com.automacao.backend.application.dto.aula.ChamadaResponse;
import com.automacao.backend.application.dto.aula.CheckinRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleResponse;
import com.automacao.backend.application.dto.presenca.PresencaLoteRequest;
import com.automacao.backend.application.dto.presenca.PresencaResponse;
import com.automacao.backend.application.usecases.aula.CheckinUseCase;
import com.automacao.backend.application.usecases.ble.DetectarPresencasBleUseCase;
import com.automacao.backend.application.usecases.aula.CloseChamadaUseCase;
import com.automacao.backend.application.usecases.aula.OpenChamadaUseCase;
import com.automacao.backend.application.usecases.aula.ReopenChamadaUseCase;
import com.automacao.backend.application.usecases.presenca.GetPresencasByAulaUseCase;
import com.automacao.backend.application.usecases.presenca.LaunchPresencasUseCase;
import org.springframework.web.bind.annotation.PutMapping;
import java.util.List;
import com.automacao.backend.application.dto.aula.AulaCancelRequest;
import com.automacao.backend.application.dto.aula.AulaExtraRequest;
import com.automacao.backend.application.dto.aula.AulaFilter;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.aula.AulaUpdateRequest;
import com.automacao.backend.application.usecases.aula.AddAulaExtraUseCase;
import com.automacao.backend.application.usecases.aula.CancelAulaUseCase;
import com.automacao.backend.application.usecases.aula.GetAllAulasUseCase;
import com.automacao.backend.application.usecases.aula.GetAulaByIdUseCase;
import com.automacao.backend.application.usecases.aula.GetChamadaUseCase;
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
    private final OpenChamadaUseCase openChamadaUseCase;
    private final CloseChamadaUseCase closeChamadaUseCase;
    private final ReopenChamadaUseCase reopenChamadaUseCase;
    private final GetChamadaUseCase getChamadaUseCase;
    private final CheckinUseCase checkinUseCase;
    private final DetectarPresencasBleUseCase detectarPresencasBleUseCase;
    private final GetPresencasByAulaUseCase getPresencasByAulaUseCase;
    private final LaunchPresencasUseCase launchPresencasUseCase;

    // ---------- Chamada (F6) ----------

    @PostMapping("/{id}/abrir-chamada")
    @Operation(summary = "Abre a chamada (check-in)",
        description = "Aula do dia, AGENDADA, em turma EM_ANDAMENTO. Retorna o código — exibir somente aos alunos em sala.")
    public ResponseEntity<AbrirChamadaResponse> abrirChamada(
        @PathVariable UUID id,
        @RequestBody(required = false) @Valid AbrirChamadaRequest request
    ) {
        return ResponseEntity.ok(openChamadaUseCase.execute(id, request));
    }

    @PostMapping("/{id}/encerrar-chamada")
    @Operation(summary = "Encerra a chamada", description = "Registra falta automática para quem não fez check-in nem foi lançado.")
    public ResponseEntity<Void> encerrarChamada(@PathVariable UUID id) {
        closeChamadaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reabrir-chamada")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reabre uma chamada encerrada (ADMIN, auditado)")
    public ResponseEntity<AbrirChamadaResponse> reabrirChamada(
        @PathVariable UUID id,
        @RequestBody(required = false) @Valid AbrirChamadaRequest request
    ) {
        return ResponseEntity.ok(reopenChamadaUseCase.execute(id, request));
    }

    @GetMapping("/{id}/chamada")
    @Operation(summary = "Consulta o código da chamada aberta",
        description = "Professor responsável ou ADMIN; retorna 422 se não houver chamada válida.")
    public ResponseEntity<ChamadaResponse> consultarChamada(@PathVariable UUID id) {
        return ResponseEntity.ok(getChamadaUseCase.execute(id));
    }

    @PostMapping("/{id}/checkin")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Check-in do estudante com o código da chamada", description = "Idempotente; tentativas limitadas (429).")
    public ResponseEntity<Void> checkin(@PathVariable UUID id, @RequestBody @Valid CheckinRequest request) {
        checkinUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/detectar-presenca")
    @Operation(summary = "Registra presenças a partir de identificadores BLE detectados",
        description = "Requer chamada aberta. Cada identificador é de uso único e expira em minutos; RSSI não autoriza presença.")
    public ResponseEntity<DetectarPresencasBleResponse> detectarPresencas(
        @PathVariable UUID id,
        @RequestBody @Valid DetectarPresencasBleRequest request
    ) {
        return ResponseEntity.ok(detectarPresencasBleUseCase.execute(id, request));
    }

    // ---------- Presenças (F6) ----------

    @GetMapping("/{id}/presencas")
    public ResponseEntity<List<PresencaResponse>> presencas(@PathVariable UUID id) {
        return ResponseEntity.ok(getPresencasByAulaUseCase.execute(id));
    }

    @PutMapping("/{id}/presencas")
    @Operation(summary = "Lançamento manual de presenças em lote",
        description = "Upsert por matrícula (origem PROFESSOR), auditado. JUSTIFICADA exige justificativa e uma ausência prévia.")
    public ResponseEntity<List<PresencaResponse>> lancarPresencas(@PathVariable UUID id, @RequestBody @Valid PresencaLoteRequest request) {
        return ResponseEntity.ok(launchPresencasUseCase.execute(id, request));
    }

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
