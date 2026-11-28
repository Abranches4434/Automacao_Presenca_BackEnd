package com.automacao.backend.application.infrastructure.security;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class CurrentUser {

    public AuthenticatedUser getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new AuthenticationCredentialsNotFoundException("Usuário não autenticado.");
        }
        return user;
    }

    public UUID usuarioId() {
        return getAuthenticatedUser().getUsuarioId();
    }

    public Optional<UUID> estudanteId() {
        return Optional.ofNullable(getAuthenticatedUser().getEstudanteId());
    }

    public Optional<UUID> professorId() {
        return Optional.ofNullable(getAuthenticatedUser().getProfessorId());
    }

    public boolean isAdmin() {
        return hasRole("ROLE_ADMIN");
    }

    public boolean isProfessor() {
        return hasRole("ROLE_PROFESSOR");
    }

    public boolean isEstudante() {
        return hasRole("ROLE_ESTUDANTE");
    }

    private boolean hasRole(String role) {
        return getAuthenticatedUser().getAuthorities().stream()
            .anyMatch(a -> role.equals(a.getAuthority()));
    }
}
