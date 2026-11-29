package com.automacao.backend.config;

import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@AllArgsConstructor
@Component
@Order(0)
public class AdminBootstrapRunner implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties securityProperties;

    @Override
    public void run(String... args) {
        if (usuarioRepository.countByAdministradorTrueAndStatusTrue() > 0) {
            return;
        }

        String email = securityProperties.getAdminBootstrap().getEmail();
        String password = securityProperties.getAdminBootstrap().getPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("Nenhum administrador ativo encontrado e ADMIN_EMAIL/ADMIN_PASSWORD não configurados.");
            return;
        }

        String emailNormalizado = email.trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            return;
        }

        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(emailNormalizado);
        admin.setCpf("00000000000");
        admin.setSenha(passwordEncoder.encode(password));
        admin.setAdministrador(true);
        admin.setSenhaTemporaria(true);
        admin.setStatus(true);

        usuarioRepository.save(admin);
        log.info("Usuário administrador inicial criado: {}", emailNormalizado);
    }
}
