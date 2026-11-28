package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.auth.MeResponse;
import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.dto.matricula.MatriculaFilter;
import com.automacao.backend.application.dto.matricula.MatriculaResponse;
import com.automacao.backend.application.usecases.grade.GetMinhaGradeSemanalUseCase;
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
