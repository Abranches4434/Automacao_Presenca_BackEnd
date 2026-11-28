package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.TokenBeacon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TokenBeaconRepository extends JpaRepository<TokenBeacon, UUID> {

    Optional<TokenBeacon> findByTokenHash(String tokenHash);

    void deleteByEstudanteIdAndExpiraEmBefore(UUID estudanteId, LocalDateTime limite);
}
