package com.automacao.backend.application.dto.auditoria;

import com.automacao.backend.domain.LogAuditoria;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.fasterxml.jackson.annotation.JsonRawValue;

import java.time.LocalDateTime;
import java.util.UUID;

public record LogAuditoriaResponse(
    UUID id,
    String entidade,
    UUID entidadeId,
    AcaoAuditoria acao,
    UUID usuarioId,
    @JsonRawValue String dadosAntes,
    @JsonRawValue String dadosDepois,
    LocalDateTime ocorridoEm,
    String ipOrigem
) {
    public static LogAuditoriaResponse fromEntity(LogAuditoria l) {
        return new LogAuditoriaResponse(
            l.getId(), l.getEntidade(), l.getEntidadeId(), l.getAcao(), l.getUsuarioId(),
            l.getDadosAntes(), l.getDadosDepois(), l.getOcorridoEm(), l.getIpOrigem());
    }
}
