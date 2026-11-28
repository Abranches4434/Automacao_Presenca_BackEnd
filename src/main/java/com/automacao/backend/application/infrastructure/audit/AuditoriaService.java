package com.automacao.backend.application.infrastructure.audit;

import com.automacao.backend.application.infrastructure.security.AuthenticatedUser;
import com.automacao.backend.domain.LogAuditoria;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.repository.LogAuditoriaRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Registro de alterações sensíveis (§5.15 / INF-03): presença, nota, encerramento/reabertura de turma.
 * Usuário e IP são obtidos do contexto da requisição; em jobs ficam nulos.
 * Nunca registrar senha, token ou código de chamada nos snapshots (§4.5).
 */
@AllArgsConstructor
@Service
public class AuditoriaService {

    private final LogAuditoriaRepository logAuditoriaRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    /** Registra na mesma transação da operação auditada (some junto se ela for desfeita). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String entidade, UUID entidadeId, AcaoAuditoria acao, Object antes, Object depois) {
        logAuditoriaRepository.save(novo(entidade, entidadeId, acao, antes, depois));
    }

    /** Registra em transação própria — para eventos que devem persistir mesmo quando a operação falha (ex.: bloqueio). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarIndependente(String entidade, UUID entidadeId, AcaoAuditoria acao, Object antes, Object depois) {
        logAuditoriaRepository.save(novo(entidade, entidadeId, acao, antes, depois));
    }

    private LogAuditoria novo(String entidade, UUID entidadeId, AcaoAuditoria acao, Object antes, Object depois) {
        LogAuditoria log = new LogAuditoria();
        log.setEntidade(entidade);
        log.setEntidadeId(entidadeId);
        log.setAcao(acao);
        log.setUsuarioId(usuarioAtual());
        log.setDadosAntes(json(antes));
        log.setDadosDepois(json(depois));
        log.setOcorridoEm(LocalDateTime.now(clock));
        log.setIpOrigem(ipAtual());
        return log;
    }

    private String json(Object dados) {
        return dados == null ? null : objectMapper.writeValueAsString(dados);
    }

    private UUID usuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AuthenticatedUser user ? user.getUsuarioId() : null;
    }

    private String ipAtual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
