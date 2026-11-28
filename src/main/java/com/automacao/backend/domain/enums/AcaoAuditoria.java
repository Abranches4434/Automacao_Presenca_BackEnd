package com.automacao.backend.domain.enums;

public enum AcaoAuditoria {
    CRIACAO,
    ALTERACAO,
    EXCLUSAO,
    ENCERRAMENTO,
    REABERTURA,
    /** Tentativa bloqueada por limite (ex.: check-in com código errado repetidas vezes — RN-PRE-04). */
    BLOQUEIO
}
