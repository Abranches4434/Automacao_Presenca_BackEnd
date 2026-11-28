package com.automacao.backend.domain;

import com.automacao.backend.domain.support.TimeRange;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class HorarioAula extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turma_id", nullable = false)
    private Turma turma;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DayOfWeek diaSemana;

    @Column(nullable = false)
    private LocalTime horaInicio;

    @Column(nullable = false)
    private LocalTime horaFim;

    @Column(length = 50)
    private String sala;

    @Column(nullable = false)
    private Boolean status = true;

    public int getDuracaoMinutos() {
        return (int) Duration.between(horaInicio, horaFim).toMinutes();
    }

    public TimeRange toTimeRange() {
        return new TimeRange(horaInicio, horaFim);
    }
}
