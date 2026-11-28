package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.usuario.ResetarSenhaResponse;
import com.automacao.backend.application.dto.usuario.UsuarioFilter;
import com.automacao.backend.application.dto.usuario.UsuarioRequest;
import com.automacao.backend.application.dto.usuario.UsuarioSenhaRequest;
import com.automacao.backend.application.dto.usuario.UsuarioShortResponse;
import com.automacao.backend.application.dto.usuario.UsuarioUpdateRequest;
import com.automacao.backend.application.usecases.usuario.*;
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
@RequestMapping("/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Usuários", description = "Gerenciamento de usuários")
public class UsuarioController {
    private final GetAllUsuariosUseCase getAllUsuariosUseCase;
    private final GetUsuarioByIdUseCase getUsuarioByIdUseCase;
    private final AddUsuarioUseCase addUsuarioUseCase;
    private final UpdateUsuarioUseCase updateUsuarioUseCase;
    private final ChangeSenhaUsuarioUseCase changeSenhaUsuarioUseCase;
    private final DisableUsuarioUseCase disableUsuarioUseCase;
    private final EnableUsuarioUseCase enableUsuarioUseCase;
    private final UnlockUsuarioUseCase unlockUsuarioUseCase;
    private final ResetSenhaAdminUseCase resetSenhaAdminUseCase;

    @GetMapping
    public ResponseEntity<Page<UsuarioShortResponse>> obterTodos(
        @ParameterObject UsuarioFilter filter,
        @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(getAllUsuariosUseCase.execute(filter, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioShortResponse> obterPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(getUsuarioByIdUseCase.execute(id));
    }

    @PostMapping
    public ResponseEntity<UsuarioShortResponse> salvar(@RequestBody @Valid UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addUsuarioUseCase.execute(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> atualizar(@PathVariable UUID id, @RequestBody @Valid UsuarioUpdateRequest request) {
        updateUsuarioUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/senha/{id}")
    public ResponseEntity<Void> trocarSenha(@PathVariable UUID id, @RequestBody @Valid UsuarioSenhaRequest request) {
        changeSenhaUsuarioUseCase.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desabilitar(@PathVariable UUID id) {
        disableUsuarioUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Void> reativar(@PathVariable UUID id) {
        enableUsuarioUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/desbloquear")
    public ResponseEntity<Void> desbloquear(@PathVariable UUID id) {
        unlockUsuarioUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/resetar-senha")
    public ResponseEntity<ResetarSenhaResponse> resetarSenha(@PathVariable UUID id) {
        return ResponseEntity.ok(resetSenhaAdminUseCase.execute(id));
    }
}
