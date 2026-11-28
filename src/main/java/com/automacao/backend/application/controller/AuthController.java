package com.automacao.backend.application.controller;

import com.automacao.backend.application.dto.auth.EsqueciSenhaRequest;
import com.automacao.backend.application.dto.auth.LoginRequest;
import com.automacao.backend.application.dto.auth.RedefinirSenhaRequest;
import com.automacao.backend.application.dto.auth.RefreshRequest;
import com.automacao.backend.application.dto.auth.TokenResponse;
import com.automacao.backend.application.usecases.auth.ForgotPasswordUseCase;
import com.automacao.backend.application.usecases.auth.LoginUseCase;
import com.automacao.backend.application.usecases.auth.LogoutAllUseCase;
import com.automacao.backend.application.usecases.auth.LogoutUseCase;
import com.automacao.backend.application.usecases.auth.RefreshTokenUseCase;
import com.automacao.backend.application.usecases.auth.ResetPasswordUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Login, refresh token, logout e redefinição de senha")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final LogoutAllUseCase logoutAllUseCase;
    private final ForgotPasswordUseCase forgotPasswordUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(
        @RequestBody @Valid LoginRequest request,
        HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(loginUseCase.execute(request, extrairIp(httpRequest), httpRequest.getHeader("User-Agent")));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
        @RequestBody @Valid RefreshRequest request,
        HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(refreshTokenUseCase.execute(request, extrairIp(httpRequest), httpRequest.getHeader("User-Agent")));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody @Valid RefreshRequest request) {
        logoutUseCase.execute(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout-todos")
    public ResponseEntity<Void> logoutTodos() {
        logoutAllUseCase.execute();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<Void> esqueciSenha(@RequestBody @Valid EsqueciSenhaRequest request) {
        forgotPasswordUseCase.execute(request);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Void> redefinirSenha(@RequestBody @Valid RedefinirSenhaRequest request) {
        resetPasswordUseCase.execute(request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Não lê X-Forwarded-For diretamente (o cliente poderia forjá-lo e burlar o rate limit).
     * Atrás de proxy, o IP real é resolvido pelo servidor via {@code server.forward-headers-strategy=native},
     * que só confia em proxies internos.
     */
    private String extrairIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
