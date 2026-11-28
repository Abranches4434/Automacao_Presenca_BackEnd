package com.automacao.backend.application.dto.auth;

import com.automacao.backend.application.dto.estudante.EstudanteShortResponse;
import com.automacao.backend.application.dto.professor.ProfessorShortResponse;
import com.automacao.backend.application.dto.usuario.UsuarioShortResponse;

import java.util.List;

public record MeResponse(
    UsuarioShortResponse usuario,
    List<String> perfis,
    EstudanteShortResponse estudante,
    ProfessorShortResponse professor
) { }
