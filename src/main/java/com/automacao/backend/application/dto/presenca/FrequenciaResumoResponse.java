package com.automacao.backend.application.dto.presenca;

import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;

import java.math.BigDecimal;

/**
 * Resumo de frequência em minutos (RN-PRE-13).
 *
 * @param frequenciaParcial         % sobre as aulas já encerradas (nulo antes da primeira aula encerrada)
 * @param frequenciaMaximaAtingivel % final se o aluno não faltar mais (1 − faltas / carga horária)
 * @param emRisco                   RN-PRE-14
 */
public record FrequenciaResumoResponse(
    int minutosPresentes,
    int minutosAusentes,
    int minutosJustificados,
    int minutosDeFalta,
    BigDecimal frequenciaParcial,
    BigDecimal frequenciaMaximaAtingivel,
    boolean emRisco
) {
    public static FrequenciaResumoResponse from(FrequenciaCalculada f) {
        return new FrequenciaResumoResponse(
            f.minutosPresentes(), f.minutosAusentes(), f.minutosJustificados(), f.minutosDeFalta(),
            f.frequenciaParcial(), f.frequenciaMaximaAtingivel(), f.emRisco());
    }
}
