package com.automacao.backend.domain.repository;

import com.automacao.backend.domain.LogAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LogAuditoriaRepository extends JpaRepository<LogAuditoria, UUID>, JpaSpecificationExecutor<LogAuditoria> {

    List<LogAuditoria> findByEntidadeAndEntidadeIdOrderByOcorridoEmDesc(String entidade, UUID entidadeId);
}
