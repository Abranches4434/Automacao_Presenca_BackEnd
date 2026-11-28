package com.automacao.backend.application.dto.avaliacao;

import com.automacao.backend.domain.enums.TipoAvaliacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AvaliacaoRequest(
    @NotBlank
    @Size(max = 100)
    String nome,

    @NotNull
    TipoAvaliacao tipo,

    /* percentual da média final; soma da turma ≤ 100 (RN-AVA-02) */
    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    BigDecimal peso,

    /* omitida = academico.nota-maxima-padrao (10.00) */
    @DecimalMin("0.01")
    @DecimalMax("999.99")
    @Digits(integer = 3, fraction = 2)
    BigDecimal notaMaxima,

    LocalDate data,

    @Size(max = 300)
    String descricao
) { }
