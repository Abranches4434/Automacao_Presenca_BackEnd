package com.automacao.backend.application.dto.professor;

public record ProfessorFilter(
    Boolean status,
    String departamento,
    String q
) { }
