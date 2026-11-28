package com.automacao.backend.application.dto.aula;

import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;

import java.time.LocalDate;
import java.util.UUID;

public record AulaFilter(
    UUID turmaId,
    LocalDate de,
    LocalDate ate,
    AulaStatus status,
    AulaTipo tipo
) { }
