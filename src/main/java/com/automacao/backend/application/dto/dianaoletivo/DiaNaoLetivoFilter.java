package com.automacao.backend.application.dto.dianaoletivo;

import java.util.UUID;

public record DiaNaoLetivoFilter(
    UUID periodoLetivoId,
    Integer ano
) { }
