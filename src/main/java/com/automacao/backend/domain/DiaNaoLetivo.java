package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.TipoDiaNaoLetivo;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class DiaNaoLetivo extends BaseEntity {

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, length = 150)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDiaNaoLetivo tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "periodo_letivo_id")
    private PeriodoLetivo periodoLetivo;
}
