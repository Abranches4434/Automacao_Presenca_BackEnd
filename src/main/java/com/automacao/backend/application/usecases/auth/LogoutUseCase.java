package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.RefreshRequest;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Transactional
    public void execute(RefreshRequest request) {
        String hash = TokenHashSupport.sha256Hex(request.refreshToken());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (!token.isRevogado()) {
                token.setRevogadoEm(LocalDateTime.now(clock));
                refreshTokenRepository.save(token);
            }
        });
    }
}
