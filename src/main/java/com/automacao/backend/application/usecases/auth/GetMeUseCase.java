package com.automacao.backend.application.usecases.auth;

import com.automacao.backend.application.dto.auth.MeResponse;
import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.application.dto.usuario.UsuarioShortResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class GetMeUseCase {

    private final UsuarioRepository usuarioRepository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public MeResponse execute() {
        Usuario usuario = usuarioRepository.findById(currentUser.usuarioId())
            .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        EstudanteShortResponse estudante = estudanteRepository.findByUsuarioIdAndStatusTrue(usuario.getId())
            .map(EstudanteShortResponse::fromEntity)
            .orElse(null);

        ProfessorShortResponse professor = professorRepository.findByUsuarioIdAndStatusTrue(usuario.getId())
            .map(ProfessorShortResponse::fromEntity)
            .orElse(null);

        List<String> perfis = new ArrayList<>();
        if (Boolean.TRUE.equals(usuario.getAdministrador())) {
            perfis.add("ADMIN");
        }
        if (professor != null) {
            perfis.add("PROFESSOR");
        }
        if (estudante != null) {
            perfis.add("ESTUDANTE");
        }

        return new MeResponse(
            UsuarioShortResponse.fromEntity(usuario),
            perfis,
            estudante,
            professor
        );
    }
}
