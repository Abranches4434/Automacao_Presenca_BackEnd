package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.auth.MeResponse;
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
}
