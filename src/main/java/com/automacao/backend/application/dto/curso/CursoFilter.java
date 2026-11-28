package com.automacao.backend.application.dto.curso;

public record CursoFilter(
    Boolean status,
    String q
) { }
