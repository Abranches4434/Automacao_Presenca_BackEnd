package com.automacao.backend.application.dto.ble;

import java.util.UUID;

public record ResultadoDeteccaoBleResponse(
    UUID identificador,
    ResultadoDeteccaoBle status,
    UUID estudanteId,
    String nome,
    String mensagem
) { }
