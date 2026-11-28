package com.automacao.backend.application.dto.auditoria;

import com.automacao.backend.domain.enums.AcaoAuditoria;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.UUID;

public record LogAuditoriaFilter(
    String entidade,
    UUID entidadeId,
    UUID usuarioId,
    AcaoAuditoria acao,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime de,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime ate
) { }
