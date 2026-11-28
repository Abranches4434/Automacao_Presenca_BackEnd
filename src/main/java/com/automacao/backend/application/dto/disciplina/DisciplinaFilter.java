package com.automacao.backend.application.dto.disciplina;

public record DisciplinaFilter(
    Boolean status,
    String q
) { }
