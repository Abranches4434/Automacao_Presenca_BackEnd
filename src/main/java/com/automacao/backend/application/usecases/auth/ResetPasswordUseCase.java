package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.RedefinirSenhaRequest;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.security.TokenHashSupport;
import com.automacao.backend.domain.PasswordResetToken;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.PasswordResetTokenRepository;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@AllArgsConstructor
@Service
public class ResetPasswordUseCase {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public void execute(RedefinirSenhaRequest request) {
        String hash = TokenHashSupport.sha256Hex(request.token());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new InvalidDataException("Token de redefinição inválido ou expirado."));

        LocalDateTime agora = LocalDateTime.now(clock);
        if (resetToken.isUsado() || resetToken.isExpirado(agora)) {
            throw new InvalidDataException("Token de redefinição inválido ou expirado.");
        }

        Usuario usuario = resetToken.getUsuario();
        if (request.novaSenha().equalsIgnoreCase(usuario.getEmail()) || request.novaSenha().equals(usuario.getCpf())) {
            throw new InvalidDataException("A senha não pode ser igual ao e-mail ou CPF.");
        }

        usuario.setSenha(passwordEncoder.encode(request.novaSenha()));
        usuario.setSenhaTemporaria(false);
        usuario.setTentativasFalhas(0);
        usuario.setBloqueadoAte(null);
        usuarioRepository.save(usuario);

        resetToken.setUsadoEm(agora);
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.revogarTodosDoUsuario(usuario.getId(), agora);
    }
}
