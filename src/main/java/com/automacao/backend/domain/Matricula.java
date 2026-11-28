package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.MatriculaSituacao;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Inscrição de um estudante em uma turma (§5.9). Cancelamento é mudança de situação, nunca DELETE físico.
 * Relações sem cascade: remover/persistir uma matrícula nunca propaga para estudante ou turma (C-10).
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class Matricula extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudante_id", nullable = false)
    private Estudante estudante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turma_id", nullable = false)
    private Turma turma;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MatriculaSituacao situacao = MatriculaSituacao.ATIVA;

    /** Preenchida no encerramento da turma (F8). */
    @Column(precision = 4, scale = 2)
    private BigDecimal mediaFinal;

    /** Percentual, preenchido no encerramento da turma (F8). */
    @Column(precision = 5, scale = 2)
    private BigDecimal frequenciaFinal;

    /**
     * Momento da matrícula, obtido do {@code Clock} da aplicação (e não do relógio do banco/JVM),
     * base da regra de matrícula tardia (RN-MAT-12).
     */
    @Column(nullable = false)
    private LocalDateTime matriculadaEm;

    private LocalDateTime trancadaEm;

    private LocalDateTime canceladaEm;

    @Column(length = 300)
    private String motivoCancelamento;

    /** D-12: disciplina fora da matriz do curso do estudante, liberada explicitamente (RN-MAT-09). */
    @Column(nullable = false)
    private Boolean extracurricular = false;

    public boolean isAtiva() {
        return situacao == MatriculaSituacao.ATIVA;
    }

    public void cancelar(LocalDateTime agora, String motivo) {
        this.situacao = MatriculaSituacao.CANCELADA;
        this.canceladaEm = agora;
        this.motivoCancelamento = motivo;
    }
}
