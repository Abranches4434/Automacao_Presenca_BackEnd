package com.automacao.backend.domain.enums;

import java.util.List;

public enum MatriculaSituacao {
    ATIVA,
    TRANCADA,
    CANCELADA,
    APROVADO,
    REPROVADO_NOTA,
    REPROVADO_FALTA;

    private static final List<MatriculaSituacao> EM_CURSO = List.of(ATIVA, TRANCADA);

    /** Matrícula ainda vigente (não cancelada e sem resultado final). */
    public static List<MatriculaSituacao> emCurso() {
        return EM_CURSO;
    }

    /** Situações de resultado — escritas apenas pelo encerramento da turma (RN-MAT-13). */
    public boolean isResultado() {
        return this == APROVADO || this == REPROVADO_NOTA || this == REPROVADO_FALTA;
    }
}
