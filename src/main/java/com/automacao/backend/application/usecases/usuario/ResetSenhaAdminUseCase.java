package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.dto.usuario.ResetarSenhaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@AllArgsConstructor
@Service
public class ResetSenhaAdminUseCase {

    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final String DIGITOS = "23456789";
    private static final String TODOS = LETRAS + DIGITOS;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public ResetarSenhaResponse execute(UUID id) {
        Usuario usuario = usuarioRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        String senhaTemporaria = gerarSenhaTemporaria();
        usuario.setSenha(passwordEncoder.encode(senhaTemporaria));
        usuario.setSenhaTemporaria(true);
        usuario.setTentativasFalhas(0);
        usuario.setBloqueadoAte(null);
        usuarioRepository.save(usuario);

        refreshTokenRepository.revogarTodosDoUsuario(usuario.getId(), LocalDateTime.now(clock));
        return new ResetarSenhaResponse(senhaTemporaria);
    }

    private String gerarSenhaTemporaria() {
        StringBuilder sb = new StringBuilder(12);
        sb.append(LETRAS.charAt(RANDOM.nextInt(LETRAS.length())));
        sb.append(DIGITOS.charAt(RANDOM.nextInt(DIGITOS.length())));
        for (int i = 2; i < 12; i++) {
            sb.append(TODOS.charAt(RANDOM.nextInt(TODOS.length())));
        }
        return sb.toString();
    }
}
