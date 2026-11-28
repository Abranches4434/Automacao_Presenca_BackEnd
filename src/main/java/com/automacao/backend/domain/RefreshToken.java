package com.automacao.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
public class RefreshToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime expiraEm;

    private LocalDateTime revogadoEm;

    private UUID substituidoPor;

    @Column(length = 45)
    private String ipOrigem;

    @Column(length = 255)
    private String userAgent;

    public boolean isRevogado() {
        return revogadoEm != null;
    }

    public boolean isExpirado(LocalDateTime agora) {
        return expiraEm.isBefore(agora);
    }
}
