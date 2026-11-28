package com.automacao.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "academico")
public class AcademicoProperties {
    private BigDecimal mediaMinima = new BigDecimal("6.00");
    private BigDecimal frequenciaMinima = new BigDecimal("75.00");
    private BigDecimal notaMaximaPadrao = new BigDecimal("10.00");
    private boolean justificadaContaComoPresente = false;
    private Matricula matricula = new Matricula();
    private Chamada chamada = new Chamada();
    private Ble ble = new Ble();

    @Getter
    @Setter
    public static class Matricula {
        private int prazoAposInicioDias = 15;
        private boolean bloquearDisciplinaAprovada = true;
    }

    @Getter
    @Setter
    public static class Chamada {
        private int duracaoPadraoMinutos = 10;
        private int tamanhoCodigo = 6;
        private int maxTentativasCheckin = 5;
        /** Janela (em minutos) em que as tentativas de check-in de um aluno numa aula são contadas (RN-PRE-04). */
        private int janelaTentativasCheckinMinutos = 60;
        /** O job encerra chamadas expiradas há mais que isso (RN-PRE-06). */
        private int encerramentoAutomaticoAposMinutos = 5;
        /** Liga/desliga o job de encerramento automático (desligado nos testes). */
        private boolean encerramentoAutomaticoHabilitado = true;
    }

    @Getter
    @Setter
    public static class Ble {
        private int validadeTokenMinutos = 10;
        private int maxIdentificadoresPorRequisicao = 300;
        private int maxEmissoesPorMinuto = 10;
        private int maxDeteccoesPorMinuto = 30;
    }
}
