package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.RefreshTokenRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.Builder;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@AllArgsConstructor
@Builder
@Service
public class DisableUsuarioUseCase {
    private final UsuarioRepository repository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Transactional
    public void execute(UUID id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (!Boolean.TRUE.equals(usuario.getStatus())) {
            return;
        }

        if (Boolean.TRUE.equals(usuario.getAdministrador())
                && repository.countByAdministradorTrueAndStatusTrue() <= 1) {
            throw new BusinessRuleException("Não é possível desativar o último administrador ativo.");
        }
        if (estudanteRepository.existsByUsuarioIdAndStatusTrue(id)) {
            throw new BusinessRuleException("Não é possível desativar um usuário com perfil de estudante ativo.");
        }
        if (professorRepository.existsByUsuarioIdAndStatusTrue(id)) {
            throw new BusinessRuleException("Não é possível desativar um usuário com perfil de professor ativo.");
        }

        usuario.setStatus(false);
        repository.save(usuario);
        refreshTokenRepository.revogarTodosDoUsuario(id, LocalDateTime.now(clock));
    }
}
