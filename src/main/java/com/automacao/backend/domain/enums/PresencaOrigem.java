package com.automacao.backend.domain.enums;

/** Quem registrou a presença: o próprio aluno (check-in/BLE), o professor (lançamento manual) ou o sistema (falta automática). */
public enum PresencaOrigem {
    CHECKIN,
    PROFESSOR,
    SISTEMA,
    BLE
}
