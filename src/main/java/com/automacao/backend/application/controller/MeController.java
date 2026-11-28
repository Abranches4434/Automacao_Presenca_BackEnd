package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.ble.TokenBleResponse;
import com.automacao.backend.application.usecases.ble.EmitirTokenBleUseCase;
import com.automacao.backend.application.usecases.relatorio.ExportarRelatoriosUseCase;
import com.automacao.backend.application.dto.relatorio.BoletimResponse;
import com.automacao.backend.application.dto.relatorio.HistoricoResponse;
import com.automacao.backend.application.usecases.relatorio.GetBoletimUseCase;
import com.automacao.backend.application.usecases.relatorio.GetHistoricoUseCase;
import com.automacao.backend.application.dto.nota.NotasMatriculaResponse;
import com.automacao.backend.application.usecases.nota.GetNotasByMatriculaUseCase;
import com.automacao.backend.application.dto.auth.MeResponse;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.usecases.grade.GetMinhaGradeSemanalUseCase;
import com.automacao.backend.application.usecases.aula.GetMinhasAulasUseCase;
import com.automacao.backend.application.usecases.presenca.GetFrequenciaMatriculaUseCase;
import com.automacao.backend.application.dto.aula.AulaResponse;
import com.automacao.backend.application.dto.presenca.FrequenciaMatriculaResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import java.time.LocalDate;
import java.util.List;
import com.automacao.backend.application.usecases.matricula.GetMinhasMatriculasUseCase;
import io.swagger.v3.oas.annotations.Operation;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.UUID;
import com.automacao.backend.application.dto.usuario.UsuarioSenhaRequest;
import com.automacao.backend.application.dto.usuario.UsuarioUpdateRequest;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.usecases.auth.GetMeUseCase;
import com.automacao.backend.application.usecases.usuario.ChangeSenhaUsuarioUseCase;
import com.automacao.backend.application.usecases.usuario.UpdateUsuarioUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/me")
@Tag(name = "Perfil", description = "Dados e ações do usuário autenticado")
public class MeController {

    private final GetMeUseCase getMeUseCase;
    private final UpdateUsuarioUseCase updateUsuarioUseCase;
    private final ChangeSenhaUsuarioUseCase changeSenhaUsuarioUseCase;
    private final CurrentUser currentUser;
    private final GetMinhasMatriculasUseCase getMinhasMatriculasUseCase;
    private final GetMinhaGradeSemanalUseCase getMinhaGradeSemanalUseCase;
    private final GetMinhasAulasUseCase getMinhasAulasUseCase;
    private final GetFrequenciaMatriculaUseCase getFrequenciaMatriculaUseCase;
    private final GetNotasByMatriculaUseCase getNotasByMatriculaUseCase;
    private final GetBoletimUseCase getBoletimUseCase;
    private final GetHistoricoUseCase getHistoricoUseCase;
    private final ExportarRelatoriosUseCase exportarRelatoriosUseCase;
    private final EmitirTokenBleUseCase emitirTokenBleUseCase;

    @PostMapping("/token-ble")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Emite identificador BLE temporário", description = "Uso único, expira em minutos e é anunciado como service UUID.")
    public ResponseEntity<TokenBleResponse> emitirTokenBle() {
        return ResponseEntity.ok(emitirTokenBleUseCase.execute());
    }

    @GetMapping("/boletim/exportar")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Exporta meu boletim", description = "formato=PDF (padrão) ou CSV.")
    public ResponseEntity<byte[]> exportarMeuBoletim(
        @RequestParam(required = false) UUID periodoLetivoId,
        @RequestParam(defaultValue = "PDF") ExportarRelatoriosUseCase.Formato formato
    ) {
        return ArquivoResponse.de(exportarRelatoriosUseCase.boletim(estudanteLogado(), periodoLetivoId, formato));
    }

    @GetMapping("/boletim")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Meu boletim", description = "Período omitido = período corrente.")
    public ResponseEntity<BoletimResponse> meuBoletim(@RequestParam(required = false) UUID periodoLetivoId) {
        return ResponseEntity.ok(getBoletimUseCase.execute(estudanteLogado(), periodoLetivoId));
    }

    @GetMapping("/historico")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Meu histórico acadêmico")
    public ResponseEntity<HistoricoResponse> meuHistorico() {
        return ResponseEntity.ok(getHistoricoUseCase.execute(estudanteLogado()));
    }

    private UUID estudanteLogado() {
        return currentUser.estudanteId()
            .orElseThrow(() -> new com.automacao.backend.application.infrastructure.exception.BusinessRuleException(
                "O usuário não possui perfil de estudante ativo."));
    }

    @GetMapping("/matriculas/{matriculaId}/notas")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Minhas notas em uma matrícula")
    public ResponseEntity<NotasMatriculaResponse> minhasNotas(@PathVariable UUID matriculaId) {
        return ResponseEntity.ok(getNotasByMatriculaUseCase.execute(matriculaId));
    }

    @GetMapping("/aulas")
    @PreAuthorize("hasRole('ESTUDANTE') or hasRole('PROFESSOR')")
    @Operation(summary = "Minhas aulas do dia", description = "data omitida = hoje. Use status CHAMADA_ABERTA para exibir o check-in.")
    public ResponseEntity<List<AulaResponse>> minhasAulas(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
        @RequestParam(required = false) GetMinhaGradeSemanalUseCase.Perfil perfil
    ) {
        return ResponseEntity.ok(getMinhasAulasUseCase.execute(data, perfil));
    }

    @GetMapping("/matriculas/{matriculaId}/presencas")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Minha frequência em uma matrícula")
    public ResponseEntity<FrequenciaMatriculaResponse> minhaFrequencia(@PathVariable UUID matriculaId) {
        return ResponseEntity.ok(getFrequenciaMatriculaUseCase.execute(matriculaId));
    }

    @GetMapping
    public ResponseEntity<MeResponse> me() {
        return ResponseEntity.ok(getMeUseCase.execute());
    }

    @PatchMapping
    public ResponseEntity<Void> atualizarPerfil(@RequestBody @Valid UsuarioUpdateRequest request) {
        updateUsuarioUseCase.execute(currentUser.usuarioId(), request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/senha")
    public ResponseEntity<Void> trocarSenha(@RequestBody @Valid UsuarioSenhaRequest request) {
        changeSenhaUsuarioUseCase.execute(currentUser.usuarioId(), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/matriculas")
    @PreAuthorize("hasRole('ESTUDANTE')")
    @Operation(summary = "Minhas matrículas", description = "Filtros opcionais: periodoLetivoId, situacao.")
    public ResponseEntity<Page<MatriculaResponse>> minhasMatriculas(
        @ParameterObject MatriculaFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getMinhasMatriculasUseCase.execute(filter, pageable));
    }

    @GetMapping("/grade-semanal")
    @PreAuthorize("hasRole('ESTUDANTE') or hasRole('PROFESSOR')")
    @Operation(summary = "Minha grade semanal",
        description = "Período omitido = período corrente. Com os dois perfis, use perfil=PROFESSOR para a grade docente.")
    public ResponseEntity<GradeSemanalResponse> minhaGradeSemanal(
        @RequestParam(required = false) UUID periodoLetivoId,
        @RequestParam(required = false) GetMinhaGradeSemanalUseCase.Perfil perfil
    ) {
        return ResponseEntity.ok(getMinhaGradeSemanalUseCase.execute(periodoLetivoId, perfil));
    }
}
