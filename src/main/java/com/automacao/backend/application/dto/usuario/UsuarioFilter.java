package com.automacao.backend.application.dto.usuario;

public record UsuarioFilter(
    Boolean status,
    String q,
    Boolean administrador
) { }
