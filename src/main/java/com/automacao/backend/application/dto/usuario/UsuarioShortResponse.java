package com.automacao.backend.application.dto.usuario;

import com.automacao.backend.domain.Usuario;

import java.util.UUID;

public record UsuarioShortResponse(
    UUID id,
    String nome,
    String email,
    boolean administrador,
    boolean status
) {
    public static UsuarioShortResponse fromEntity(Usuario usuario) {
        return new UsuarioShortResponse(
            usuario.getId(),
            usuario.getNome(),
            usuario.getEmail(),
            Boolean.TRUE.equals(usuario.getAdministrador()),
            Boolean.TRUE.equals(usuario.getStatus())
        );
    }
}
