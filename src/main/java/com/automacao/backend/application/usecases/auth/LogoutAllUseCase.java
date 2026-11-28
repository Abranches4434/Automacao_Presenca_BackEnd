package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class LogoutAllUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Transactional
    public void execute() {
        refreshTokenRepository.revogarTodosDoUsuario(currentUser.usuarioId(), LocalDateTime.now(clock));
    }
}
