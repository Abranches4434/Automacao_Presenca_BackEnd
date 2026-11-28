package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.EsqueciSenhaRequest;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.domain.PasswordResetToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.PasswordResetTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@AllArgsConstructor
@Service
public class ForgotPasswordUseCase {

    private static final long VALIDADE_MINUTOS = 30;

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final Clock clock;

    @Transactional
    public void execute(EsqueciSenhaRequest request) {
        String email = request.email().trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getStatus())) {
            return;
        }

        String rawToken = TokenHashSupport.generateOpaqueToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUsuario(usuario);
        resetToken.setTokenHash(TokenHashSupport.sha256Hex(rawToken));
        resetToken.setExpiraEm(LocalDateTime.now(clock).plusMinutes(VALIDADE_MINUTOS));
        passwordResetTokenRepository.save(resetToken);

        // O envio de e-mail será acoplado na Fase F9; nunca registrar o token em log de produção.
        log.info("Solicitação de redefinição de senha registrada para o usuário {}", usuario.getId());
    }
}
