package com.automacao.backend.application.usecases.usuario;

import com.automacao.backend.application.dto.usuario.UsuarioRequest;
import com.automacao.backend.application.dto.usuario.UsuarioShortResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class AddUsuarioUseCase {
    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    @Transactional
    public UsuarioShortResponse execute(UsuarioRequest request) {
        String emailNormalizado = request.email().trim().toLowerCase();
        String cpfNormalizado = request.cpf().replaceAll("\\D", "");

        validate(emailNormalizado, cpfNormalizado, request.senha());

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setCpf(cpfNormalizado);
        usuario.setSenha(encoder.encode(request.senha()));

        repository.save(usuario);
        return UsuarioShortResponse.fromEntity(usuario);
    }

    private void validate(String email, String cpf, String senha) {
        if (repository.existsByEmail(email)) {
            throw new DataAlreadyRegistered("Não é possível registrar um usuário com esse email.");
        }
        if (repository.existsByCpf(cpf)) {
            throw new DataAlreadyRegistered("Não é possível registrar um usuário com esse cpf.");
        }
        if (senha.equalsIgnoreCase(email) || senha.equals(cpf)) {
            throw new InvalidDataException("A senha não pode ser igual ao e-mail ou CPF.");
        }
    }
}
