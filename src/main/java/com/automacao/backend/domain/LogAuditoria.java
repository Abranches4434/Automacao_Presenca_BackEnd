package com.automacao.backend.domain;

import com.automacao.backend.domain.enums.AcaoAuditoria;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Trilha de auditoria de alterações sensíveis (§5.15). Somente INSERT — a entidade é imutável.
 * {@code dadosAntes}/{@code dadosDepois} guardam um JSON com o estado relevante (jsonb no Postgres).
 */
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
@Immutable
@Entity
public class LogAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID id;

    @ToString.Include
    @Column(nullable = false, length = 60)
    private String entidade;

    @Column(nullable = false)
    private UUID entidadeId;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AcaoAuditoria acao;

    /** Nulo para ações do sistema (jobs). */
    private UUID usuarioId;

    @JdbcTypeCode(SqlTypes.JSON)
    private String dadosAntes;

    @JdbcTypeCode(SqlTypes.JSON)
    private String dadosDepois;

    @Column(nullable = false)
    private LocalDateTime ocorridoEm;

    @Column(length = 45)
    private String ipOrigem;
}
