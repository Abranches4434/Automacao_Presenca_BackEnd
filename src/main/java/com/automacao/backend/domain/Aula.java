package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.AulaTipo;
import com.automacao.backend.domain.support.TimeRange;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Instância datada de um horário (ou aula extra/reposição sem horário). Âncora da presença (§5.7).
 * Horários e sala são copiados do {@link HorarioAula} para preservar o histórico se o slot mudar.
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class Aula extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turma_id", nullable = false)
    private Turma turma;

    /** Nulo para aulas de reposição/extras. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "horario_aula_id")
    private HorarioAula horarioAula;

    @ToString.Include
    @Column(nullable = false)
    private LocalDate data;

    @ToString.Include
    @Column(nullable = false)
    private LocalTime horaInicio;

    @Column(nullable = false)
    private LocalTime horaFim;

    @Column(nullable = false)
    private Integer duracaoMinutos;

    @Column(length = 50)
    private String sala;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AulaTipo tipo = AulaTipo.REGULAR;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AulaStatus status = AulaStatus.AGENDADA;

    @Column(length = 1000)
    private String conteudo;

    @Column(length = 300)
    private String motivoCancelamento;

    private LocalDateTime chamadaAbertaEm;

    private LocalDateTime chamadaExpiraEm;

    @Column(length = 10)
    private String codigoChamada;

    @Version
    private Long versao;

    /** Define horário de início/fim e recalcula a duração persistida. */
    public void definirHorario(LocalTime inicio, LocalTime fim) {
        this.horaInicio = inicio;
        this.horaFim = fim;
        this.duracaoMinutos = (int) Duration.between(inicio, fim).toMinutes();
    }

    public void cancelar(String motivo) {
        this.status = AulaStatus.CANCELADA;
        this.motivoCancelamento = motivo;
        this.codigoChamada = null;
        this.chamadaExpiraEm = null;
    }

    public boolean isCancelada() {
        return status == AulaStatus.CANCELADA;
    }

    public TimeRange toTimeRange() {
        return new TimeRange(horaInicio, horaFim);
    }
}
