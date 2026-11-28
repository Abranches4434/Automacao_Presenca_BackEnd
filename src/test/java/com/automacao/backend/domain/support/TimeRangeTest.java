package com.automacao.backend.domain.support;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeRangeTest {

    @Test
    void deveDetectarSobreposicaoCorretamente() {
        TimeRange a = new TimeRange(LocalTime.of(18, 0), LocalTime.of(19, 0));
        TimeRange b = new TimeRange(LocalTime.of(18, 30), LocalTime.of(19, 30));
        TimeRange c = new TimeRange(LocalTime.of(17, 0), LocalTime.of(20, 0));

        assertTrue(a.overlaps(b));
        assertTrue(b.overlaps(a));
        assertTrue(a.overlaps(c));
    }

    @Test
    void blocosConsecutivosNaoDevemSobrepor() {
        // Ex: 18:00 - 18:40 e 18:40 - 19:20
        TimeRange bloco1 = new TimeRange(LocalTime.of(18, 0), LocalTime.of(18, 40));
        TimeRange bloco2 = new TimeRange(LocalTime.of(18, 40), LocalTime.of(19, 20));

        assertFalse(bloco1.overlaps(bloco2));
        assertFalse(bloco2.overlaps(bloco1));
    }

    @Test
    void deveValidarFimPosteriorAoInicio() {
        assertThrows(IllegalArgumentException.class, () ->
            new TimeRange(LocalTime.of(19, 0), LocalTime.of(18, 0)));
        assertThrows(IllegalArgumentException.class, () ->
            new TimeRange(LocalTime.of(18, 0), LocalTime.of(18, 0)));
    }
}
