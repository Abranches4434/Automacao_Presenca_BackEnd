package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Comparecimento de uma matrícula em uma aula (§5.10). Única por (aula, matrícula).
 * Invariante: {@code matricula.turma == aula.turma} — validada nos use cases e reforçada por trigger (V8).
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class Presenca extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aula_id", nullable = false)
    private Aula aula;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private Matricula matricula;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PresencaSituacao situacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PresencaOrigem origem;

    @Column(nullable = false)
    private LocalDateTime registradaEm;

    /** Nulo quando a origem é SISTEMA. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    @Column(length = 500)
    private String justificativa;

    public void registrar(PresencaSituacao situacao, PresencaOrigem origem, LocalDateTime quando, Usuario por, String justificativa) {
        this.situacao = situacao;
        this.origem = origem;
        this.registradaEm = quando;
        this.registradaPor = por;
        this.justificativa = situacao == PresencaSituacao.JUSTIFICADA ? justificativa : null;
    }
}
