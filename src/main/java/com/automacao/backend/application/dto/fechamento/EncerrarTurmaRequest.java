package com.automacao.backend.application.dto.fechamento;

/**
 * @param forcar somente ADMIN: encerra mesmo com aulas já ocorridas sem chamada encerrada — elas são encerradas
 *               (gerando falta automática) antes do cálculo (§6.8, passos 1–2)
 */
public record EncerrarTurmaRequest(Boolean forcar) { }
