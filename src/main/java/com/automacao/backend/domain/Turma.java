package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.TurmaSituacao;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
public class Turma extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disciplina_id", nullable = false)
    private Disciplina disciplina;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "periodo_letivo_id", nullable = false)
    private PeriodoLetivo periodoLetivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @ToString.Include
    @Column(nullable = false, length = 10)
    private String codigo;

    @Column(nullable = false)
    private Integer vagas;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TurmaSituacao situacao = TurmaSituacao.ABERTA;

    private LocalDateTime encerradaEm;

    @Version
    private Long versao;

    @OneToMany(mappedBy = "turma")
    private List<HorarioAula> horarios = new ArrayList<>();

    @OneToMany(mappedBy = "turma")
    private List<Aula> aulas = new ArrayList<>();

    @OneToMany(mappedBy = "turma")
    private List<Matricula> matriculas = new ArrayList<>();
}
