package com.automacao.backend.application.infrastructure.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.UUID;

@Getter
public class AuthenticatedUser implements UserDetails {
    private final UUID usuarioId;
    private final String email;
    private final String senhaHash;
    private final boolean ativo;
    private final boolean bloqueado;
    private final UUID estudanteId;
    private final UUID professorId;
    private final Collection<? extends GrantedAuthority> authorities;
    /** SEC-02: senha inicial/resetada pelo admin — o usuário precisa trocá-la antes de usar o restante da API. */
    private final boolean senhaTemporaria;

    public AuthenticatedUser(
        UUID usuarioId,
        String email,
        String senhaHash,
        boolean ativo,
        boolean bloqueado,
        UUID estudanteId,
        UUID professorId,
        Collection<? extends GrantedAuthority> authorities
    ) {
        this(usuarioId, email, senhaHash, ativo, bloqueado, estudanteId, professorId, authorities, false);
    }

    public AuthenticatedUser(
        UUID usuarioId,
        String email,
        String senhaHash,
        boolean ativo,
        boolean bloqueado,
        UUID estudanteId,
        UUID professorId,
        Collection<? extends GrantedAuthority> authorities,
        boolean senhaTemporaria
    ) {
        this.usuarioId = usuarioId;
        this.email = email;
        this.senhaHash = senhaHash;
        this.ativo = ativo;
        this.bloqueado = bloqueado;
        this.estudanteId = estudanteId;
        this.professorId = professorId;
        this.authorities = authorities;
        this.senhaTemporaria = senhaTemporaria;
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !bloqueado;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}
