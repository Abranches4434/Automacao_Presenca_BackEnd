package com.automacao.backend.application.controller;

import com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase;
import com.automacao.backend.application.dto.fechamento.EncerrarTurmaRequest;
import com.automacao.backend.application.dto.fechamento.FechamentoTurmaResponse;
import com.automacao.backend.application.dto.fechamento.ReabrirTurmaRequest;
import com.automacao.backend.application.dto.relatorio.DiarioClasseResponse;
import com.automacao.backend.application.usecases.relatorio.GetDiarioClasseUseCase;
import com.automacao.backend.application.dto.nota.PautaResponse;
import com.automacao.backend.application.usecases.nota.GetPautaUseCase;
import com.automacao.backend.application.dto.aula.GeracaoAulasResponse;
import com.automacao.backend.application.dto.horarioaula.HorarioAulaRequest;
import com.automacao.backend.application.dto.horarioaula.HorarioAulaResponse;
import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.usecases.matricula.GetMatriculasDaTurmaUseCase;
import com.automacao.backend.application.usecases.presenca.GetFrequenciaTurmaUseCase;
import com.automacao.backend.application.dto.presenca.FrequenciaTurmaResponse;
import com.automacao.backend.application.dto.turma.TurmaFilter;
import com.automacao.backend.application.dto.turma.TurmaRequest;
import com.automacao.backend.application.dto.turma.TurmaResponse;
import com.automacao.backend.application.dto.turma.TurmaUpdateRequest;
import com.automacao.backend.application.usecases.horarioaula.AddHorarioAulaUseCase;
import com.automacao.backend.application.usecases.horarioaula.GetHorariosByTurmaUseCase;
import com.automacao.backend.application.usecases.aula.GenerateAulasUseCase;
import com.automacao.backend.application.usecases.turma.*;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping("/turmas")
@Tag(name = "Turmas", description = "Gerenciamento de turmas e ofertas")
public class TurmaController {

    private final GetAllTurmasUseCase getAllTurmasUseCase;
    private final GetTurmaByIdUseCase getTurmaByIdUseCase;
    private final AddTurmaUseCase addTurmaUseCase;
    private final UpdateTurmaUseCase updateTurmaUseCase;
    private final StartTurmaUseCase startTurmaUseCase;
    private final CancelTurmaUseCase cancelTurmaUseCase;
    private final AddHorarioAulaUseCase addHorarioAulaUseCase;
    private final GetHorariosByTurmaUseCase getHorariosByTurmaUseCase;
    private final GenerateAulasUseCase generateAulasUseCase;
    private final GetMatriculasDaTurmaUseCase getMatriculasDaTurmaUseCase;
    private final GetFrequenciaTurmaUseCase getFrequenciaTurmaUseCase;
    private final GetPautaUseCase getPautaUseCase;
    private final CloseTurmaUseCase closeTurmaUseCase;
    private final ReopenTurmaUseCase reopenTurmaUseCase;
    private final GetDiarioClasseUseCase getDiarioClasseUseCase;
    private final ExportarRelatoriosUseCase exportarRelatoriosUseCase;

    @GetMapping("/{id}/diario/exportar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Exporta o diário de classe", description = "formato=PDF (padrão) ou CSV (separador ';', UTF-8).")
    public ResponseEntity<byte[]> exportarDiario(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "PDF") ExportarRelatoriosUseCase.Formato formato
    ) {
        return ArquivoResponse.de(exportarRelatoriosUseCase.diario(id, formato));
    }

    @GetMapping("/{id}/pauta/exportar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Exporta a pauta de notas", description = "formato=PDF (padrão) ou CSV.")
    public ResponseEntity<byte[]> exportarPauta(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "PDF") ExportarRelatoriosUseCase.Formato formato
    ) {
        return ArquivoResponse.de(exportarRelatoriosUseCase.pauta(id, formato));
    }

    @PostMapping("/{id}/encerrar")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Encerra a turma (fechamento)",
        description = "Exige soma de pesos = 100 e nenhuma aula já ocorrida sem chamada encerrada (forcar=true só ADMIN). "
            + "Calcula média e frequência finais e o resultado de cada matrícula; a turma vira somente leitura.")
    public ResponseEntity<FechamentoTurmaResponse> encerrar(
        @PathVariable UUID id,
        @RequestBody(required = false) EncerrarTurmaRequest request
    ) {
        return ResponseEntity.ok(closeTurmaUseCase.execute(id, request));
    }

    @PostMapping("/{id}/reabrir")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reabre turma encerrada (ADMIN)", description = "Zera os resultados das matrículas; auditado com o motivo.")
    public ResponseEntity<Void> reabrir(@PathVariable UUID id, @RequestBody @Valid ReabrirTurmaRequest request) {
        reopenTurmaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/diario")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Diário de classe", description = "Matriz aluno × aula (P/F/J), conteúdo ministrado e totais por aluno.")
    public ResponseEntity<DiarioClasseResponse> diario(@PathVariable UUID id) {
        return ResponseEntity.ok(getDiarioClasseUseCase.execute(id));
    }

    @GetMapping("/{id}/pauta")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Pauta de notas", description = "Matriz aluno × avaliação com médias parcial e final.")
    public ResponseEntity<PautaResponse> pauta(@PathVariable UUID id) {
        return ResponseEntity.ok(getPautaUseCase.execute(id));
    }

    @GetMapping("/{id}/frequencia")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Frequência da turma", description = "Por matrícula ativa: minutos, % parcial, % máxima atingível e emRisco.")
    public ResponseEntity<FrequenciaTurmaResponse> frequencia(@PathVariable UUID id) {
        return ResponseEntity.ok(getFrequenciaTurmaUseCase.execute(id));
    }

    @GetMapping("/{id}/matriculas")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROFESSOR')")
    @Operation(summary = "Matrículas da turma", description = "ADMIN ou professor responsável. Filtro opcional: situacao.")
    public ResponseEntity<Page<MatriculaResponse>> obterMatriculas(
        @PathVariable UUID id,
        @ParameterObject MatriculaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getMatriculasDaTurmaUseCase.execute(id, filter, pageable));
    }

    @PostMapping("/{id}/gerar-aulas")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Gera as aulas datadas da turma",
        description = "Cria uma aula por horário ativo e data do período, pulando dias não letivos. "
            + "Idempotente: reexecutar só cria o que falta e reconcilia as aulas futuras agendadas."
    )
    public ResponseEntity<GeracaoAulasResponse> gerarAulas(@PathVariable UUID id) {
        return ResponseEntity.ok(generateAulasUseCase.execute(id));
    }

    @GetMapping
    public ResponseEntity<Page<TurmaResponse>> obterTodos(
        @ParameterObject TurmaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllTurmasUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TurmaResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getTurmaByIdUseCase.execute(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TurmaResponse> salvar(@RequestBody @Valid TurmaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addTurmaUseCase.execute(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid TurmaUpdateRequest request) {
        updateTurmaUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> iniciar(@PathVariable UUID id) {
        startTurmaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> cancelar(@PathVariable UUID id) {
        cancelTurmaUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/horarios")
    public ResponseEntity<List<HorarioAulaResponse>> obterHorarios(@PathVariable UUID id) {
        return ResponseEntity.ok(getHorariosByTurmaUseCase.execute(id));
    }

    @PostMapping("/{id}/horarios")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HorarioAulaResponse> adicionarHorario(
        @PathVariable UUID id,
        @RequestBody @Valid HorarioAulaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addHorarioAulaUseCase.execute(id, request));
    }
}
