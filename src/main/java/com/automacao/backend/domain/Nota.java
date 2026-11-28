package com.automacao.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Valor obtido por uma matrícula em uma avaliação (§5.12). Nota não lançada = ausência de linha (≠ zero).
 * Invariante {@code matricula.turma == avaliacao.turma} validada no use case e por trigger (V10).
 * {@code @Version}: duas edições concorrentes da mesma nota → 409 (RN-NOT-04).
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class Nota extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private Matricula matricula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliacao_id", nullable = false)
    private Avaliacao avaliacao;

    @ToString.Include
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal valor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lancada_por_id", nullable = false)
    private Usuario lancadaPor;

    @Column(nullable = false)
    private LocalDateTime lancadaEm;

    @Version
    private Long versao;
}
