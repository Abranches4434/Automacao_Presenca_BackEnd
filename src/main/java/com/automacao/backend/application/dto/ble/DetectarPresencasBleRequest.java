package com.automacao.backend.application.dto.ble;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record DetectarPresencasBleRequest(
    @NotNull UUID aulaId,
    @NotEmpty @Size(max = 300) List<@Valid DeteccaoBleRequest> alunosDetectados
) { }
