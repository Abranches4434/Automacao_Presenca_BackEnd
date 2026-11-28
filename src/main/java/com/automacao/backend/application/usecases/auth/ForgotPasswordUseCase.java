package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.EsqueciSenhaRequest;
import com.automacao.backend.application.infrastructure.email.EmailService;
import com.automacao.backend.application.infrastructure.exception.TooManyRequestsException;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.config.SecurityProperties;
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

/**
 * POST /auth/esqueci-senha — a resposta é sempre 202 (não revela se o e-mail existe). Gera um token de uso único,
 * guarda só o hash e envia o link por e-mail (F9). Pedidos repetidos para o mesmo e-mail são limitados em silêncio.
 */
@Slf4j
@AllArgsConstructor
@Service
public class ForgotPasswordUseCase {

    private static final int MAX_PEDIDOS_POR_HORA = 3;

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final RateLimitService rateLimitService;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    @Transactional
    public void execute(EsqueciSenhaRequest request) {
        String email = request.email().trim().toLowerCase();
        try {
            rateLimitService.checkAndConsume("esqueci-senha:" + email, MAX_PEDIDOS_POR_HORA, 3600);
        } catch (TooManyRequestsException ex) {
            log.warn("Pedidos de redefinição de senha acima do limite para um mesmo e-mail; ignorado.");
            return;
        }

        Usuario usuario = usuarioRepository.findByEmail(email).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getStatus())) {
            return;
        }

        String rawToken = TokenHashSupport.generateOpaqueToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUsuario(usuario);
        resetToken.setTokenHash(TokenHashSupport.sha256Hex(rawToken));
        resetToken.setExpiraEm(LocalDateTime.now(clock).plusMinutes(securityProperties.getRedefinicaoSenha().getValidadeMinutos()));
        passwordResetTokenRepository.save(resetToken);

        emailService.enviarRedefinicaoSenha(usuario, rawToken);
    }
}
