package com.automacao.backend.application.dto.matriz;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** A disciplina do item é imutável; para trocar, remova e inclua outro item. */
public record MatrizItemUpdateRequest(
    @NotNull
    @Positive
    Integer periodoSugerido,

    @NotNull
    Boolean obrigatoria
) { }
