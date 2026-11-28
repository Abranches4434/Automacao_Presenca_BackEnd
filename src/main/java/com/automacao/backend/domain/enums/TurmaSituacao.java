package com.automacao.backend.domain.enums;

import java.util.List;

public enum TurmaSituacao {
    ABERTA,
    EM_ANDAMENTO,
    ENCERRADA,
    CANCELADA;

    private static final List<TurmaSituacao> ATIVAS = List.of(ABERTA, EM_ANDAMENTO);

    /** Situações em que a turma ainda aceita alterações (não encerrada nem cancelada). */
    public static List<TurmaSituacao> ativas() {
        return ATIVAS;
    }

    public boolean isAtiva() {
        return ATIVAS.contains(this);
    }
}
