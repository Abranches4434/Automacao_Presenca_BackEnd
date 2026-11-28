package com.automacao.backend.application.infrastructure.security;

import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;
    private final Clock clock;

    @Override
    public AuthenticatedUser loadUserByUsername(String email) throws UsernameNotFoundException {
        String emailNormalizado = email.trim().toLowerCase();
        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));

        return buildAuthenticatedUser(usuario);
    }

    public AuthenticatedUser buildAuthenticatedUser(Usuario usuario) {
        UUID estudanteId = estudanteRepository.findByUsuarioIdAndStatusTrue(usuario.getId())
                .map(estudante -> estudante.getId())
                .orElse(null);

        UUID professorId = professorRepository.findByUsuarioIdAndStatusTrue(usuario.getId())
                .map(professor -> professor.getId())
                .orElse(null);

        List<GrantedAuthority> authorities = new ArrayList<>();
        if (Boolean.TRUE.equals(usuario.getAdministrador())) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        if (professorId != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_PROFESSOR"));
        }
        if (estudanteId != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ESTUDANTE"));
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        boolean bloqueado = usuario.getBloqueadoAte() != null && usuario.getBloqueadoAte().isAfter(agora);

        return new AuthenticatedUser(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getSenha(),
                Boolean.TRUE.equals(usuario.getStatus()),
                bloqueado,
                estudanteId,
                professorId,
                authorities,
                Boolean.TRUE.equals(usuario.getSenhaTemporaria()));
    }
}
