package com.automacao.backend.domain.service;

import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculoAcademicoServiceTest {

    private final AcademicoProperties props = new AcademicoProperties();
    private final CalculoAcademicoService calculo = new CalculoAcademicoService(props);

    @Test
    void rnPre13_frequenciaEmMinutosPorBloco() {
        // Segunda: 2 blocos de 40 min — presente no 1º, ausente no 2º. Quarta: 45 min presente.
        FrequenciaCalculada f = calculo.calcularFrequencia(List.of(
            new RegistroFrequencia(40, PresencaSituacao.PRESENTE),
            new RegistroFrequencia(40, PresencaSituacao.AUSENTE),
            new RegistroFrequencia(45, PresencaSituacao.PRESENTE)
        ), 60);

        assertEquals(85, f.minutosPresentes());
        assertEquals(40, f.minutosDeFalta());
        assertEquals(new BigDecimal("68.00"), f.frequenciaParcial());              // 85/125
        assertEquals(new BigDecimal("98.89"), f.frequenciaMaximaAtingivel());      // 1 − 40/3600
        assertTrue(f.emRisco(), "Parcial abaixo de 75% já sinaliza risco");
    }

    @Test
    void d04_justificadaNaoContaComoPresencaPorPadrao() {
        List<RegistroFrequencia> registros = List.of(
            new RegistroFrequencia(50, PresencaSituacao.PRESENTE),
            new RegistroFrequencia(50, PresencaSituacao.JUSTIFICADA));

        assertEquals(new BigDecimal("50.00"), calculo.calcularFrequencia(registros, 60).frequenciaParcial());

        props.setJustificadaContaComoPresente(true);
        assertEquals(new BigDecimal("100.00"), calculo.calcularFrequencia(registros, 60).frequenciaParcial());
    }

    @Test
    void semAulaEncerradaAParcialEhNulaESemRisco() {
        FrequenciaCalculada f = calculo.calcularFrequencia(List.of(), 60);

        assertNull(f.frequenciaParcial());
        assertEquals(new BigDecimal("100.00"), f.frequenciaMaximaAtingivel());
        assertFalse(f.emRisco());
    }

    @Test
    void rnPre14_emRiscoQuandoNemComPresencaTotalAtingeOMinimo() {
        // Disciplina de 10h (600 min); 160 min de falta → máximo atingível 73,33% < 75%
        FrequenciaCalculada f = calculo.calcularFrequencia(List.of(
            new RegistroFrequencia(160, PresencaSituacao.AUSENTE),
            new RegistroFrequencia(800, PresencaSituacao.PRESENTE)
        ), 10);

        assertEquals(new BigDecimal("83.33"), f.frequenciaParcial());
        assertEquals(new BigDecimal("73.33"), f.frequenciaMaximaAtingivel());
        assertTrue(f.emRisco());
    }

    @Test
    void mediasParcialEFinalComNotaNormalizadaEAvaliacaoSemNota() {
        // P1 peso 40 (nota 8/10) · Trabalho peso 30 (15/20 → 7,5) · P2 peso 30 sem nota
        var media = calculo.calcularMedia(List.of(
            new CalculoAcademicoService.NotaAvaliacao(new BigDecimal("40"), new BigDecimal("10"), new BigDecimal("8")),
            new CalculoAcademicoService.NotaAvaliacao(new BigDecimal("30"), new BigDecimal("20"), new BigDecimal("15")),
            new CalculoAcademicoService.NotaAvaliacao(new BigDecimal("30"), new BigDecimal("10"), null)
        ));

        assertEquals(new BigDecimal("7.79"), media.mediaParcial()); // (320 + 225) / 70 = 7,7857
        assertEquals(new BigDecimal("5.45"), media.mediaFinal());   // 545 / 100 — P2 sem nota conta 0
        assertEquals(new BigDecimal("100.00"), media.somaPesos());
    }

    @Test
    void semNotaLancadaParcialEhNulaEFinalZero() {
        var media = calculo.calcularMedia(List.of(
            new CalculoAcademicoService.NotaAvaliacao(new BigDecimal("50"), new BigDecimal("10"), null)));

        assertNull(media.mediaParcial());
        assertEquals(new BigDecimal("0.00"), media.mediaFinal());
    }

    @Test
    void frequenciaFinalNuncaFicaNegativa() {
        assertEquals(new BigDecimal("0.00"), calculo.frequenciaFinal(5000, 1));
    }
}
