package com.automacao.backend.domain.support;

import java.time.LocalTime;

public record TimeRange(LocalTime inicio, LocalTime fim) {
    public TimeRange {
        if (inicio == null || fim == null) {
            throw new IllegalArgumentException("Início e fim não podem ser nulos.");
        }
        if (!fim.isAfter(inicio)) {
            throw new IllegalArgumentException("Hora fim deve ser estritamente posterior à hora início.");
        }
    }

    public boolean overlaps(TimeRange other) {
        if (other == null) return false;
        // Intervalos [A, B) e [C, D) sobrepõem se max(A, C) < min(B, D)
        // Blocos consecutivos (ex: 18:00-18:40 e 18:40-19:20) NÃO sobrepõem
        return this.inicio.isBefore(other.fim) && other.inicio.isBefore(this.fim);
    }
}
