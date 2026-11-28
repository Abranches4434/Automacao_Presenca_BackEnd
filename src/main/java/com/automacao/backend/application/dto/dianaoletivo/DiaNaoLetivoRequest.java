package com.automacao.backend.application.dto.dianaoletivo;

import com.automacao.backend.domain.enums.TipoDiaNaoLetivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record DiaNaoLetivoRequest(
    @NotNull
    LocalDate data,

    @NotBlank
    @Size(max = 150)
    String descricao,

    @NotNull
    TipoDiaNaoLetivo tipo,

    UUID periodoLetivoId
) { }
