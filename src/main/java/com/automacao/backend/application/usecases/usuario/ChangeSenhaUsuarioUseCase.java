package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.dto.usuario.UsuarioSenhaRequest;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@AllArgsConstructor
@Service
public class ChangeSenhaUsuarioUseCase {
    private final UsuarioRepository repository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder encoder;
    private final Clock clock;

    @Transactional
    public void execute(UUID id, UsuarioSenhaRequest request) {
        Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (!encoder.matches(request.senhaAntiga(), usuario.getSenha())) {
            throw new InvalidDataException("Senha atual incorreta.");
        }
        if (request.novaSenha().equals(request.senhaAntiga())) {
            throw new InvalidDataException("A nova senha deve ser diferente da senha atual.");
        }
        if (request.novaSenha().equalsIgnoreCase(usuario.getEmail()) || request.novaSenha().equals(usuario.getCpf())) {
            throw new InvalidDataException("A senha não pode ser igual ao e-mail ou CPF.");
        }

        usuario.setSenha(encoder.encode(request.novaSenha()));
        usuario.setSenhaTemporaria(false);
        repository.save(usuario);
        refreshTokenRepository.revogarTodosDoUsuario(id, LocalDateTime.now(clock));
    }
}
