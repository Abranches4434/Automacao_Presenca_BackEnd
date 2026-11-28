package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.dto.usuario.UsuarioUpdateRequest;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class UpdateUsuarioUseCase {
    private final UsuarioRepository repository;

    @Transactional
    public void execute(UUID id, UsuarioUpdateRequest request) {
        Usuario usuario = repository.findById(id)
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        String emailNormalizado = request.email().trim().toLowerCase();
        validate(id, emailNormalizado);

        usuario.setNome(request.nome().trim());
        usuario.setEmail(emailNormalizado);
        repository.save(usuario);
    }

    private void validate(UUID id, String email) {
        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new DataAlreadyRegistered("Já existe outro usuário cadastrado com esse email.");
        }
    }
}
