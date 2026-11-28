package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.CheckinRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.exception.TooManyRequestsException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * RN-PRE-03/04: check-in do aluno com o código da chamada. Idempotente — repetir não duplica.
 * O estudante vem do token (nunca do corpo). Tentativas limitadas por aluno/aula; excesso → 429 + auditoria.
 * O lock da matrícula serializa check-ins simultâneos do mesmo aluno sem travar os demais.
 */
@AllArgsConstructor
@Service
public class CheckinUseCase {

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CurrentUser currentUser;
    private final RateLimitService rateLimitService;
    private final AuditoriaService auditoriaService;
    private final AcademicoProperties academicoProperties;
    private final Clock clock;

    @Transactional
    public void execute(UUID aulaId, CheckinRequest request) {
        UUID usuarioId = currentUser.usuarioId();
        UUID estudanteId = currentUser.estudanteId()
            .orElseThrow(() -> new ForbiddenOperationException("Check-in é restrito a estudantes."));

        consumirTentativa(usuarioId, estudanteId, aulaId);

        Aula aula = aulaRepository.findById(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        Matricula matricula = matriculaRepository
            .findForUpdateByEstudanteAndTurma(estudanteId, aula.getTurma().getId(), MatriculaSituacao.ATIVA)
            .orElseThrow(() -> new ForbiddenOperationException("Você não possui matrícula ativa nesta turma."));

        LocalDateTime agora = LocalDateTime.now(clock);
        if (aula.getStatus() != AulaStatus.CHAMADA_ABERTA) {
            throw new BusinessRuleException("A chamada desta aula não está aberta.");
        }
        if (agora.isAfter(aula.getChamadaExpiraEm())) {
            throw new BusinessRuleException("O prazo de check-in desta aula expirou.");
        }
        if (!codigoConfere(aula.getCodigoChamada(), request.codigo())) {
            throw new BusinessRuleException("Código de chamada inválido.");
        }

        Presenca presenca = presencaRepository.findByAulaIdAndMatriculaId(aulaId, matricula.getId()).orElse(null);
        if (presenca != null && presenca.getSituacao() == PresencaSituacao.PRESENTE) {
            return; // idempotente
        }
        if (presenca == null) {
            presenca = new Presenca();
            presenca.setAula(aula);
            presenca.setMatricula(matricula);
        }
        presenca.registrar(PresencaSituacao.PRESENTE, PresencaOrigem.CHECKIN, agora,
            usuarioRepository.getReferenceById(usuarioId), null);
        presencaRepository.save(presenca);
    }

    private void consumirTentativa(UUID usuarioId, UUID estudanteId, UUID aulaId) {
        var chamada = academicoProperties.getChamada();
        try {
            rateLimitService.checkAndConsume("checkin:" + usuarioId + ":" + aulaId,
                chamada.getMaxTentativasCheckin(), chamada.getJanelaTentativasCheckinMinutos() * 60L);
        } catch (TooManyRequestsException ex) {
            auditoriaService.registrarIndependente("Aula", aulaId, AcaoAuditoria.BLOQUEIO, null,
                Map.of("motivo", "LIMITE_TENTATIVAS_CHECKIN", "estudanteId", estudanteId));
            throw ex;
        }
    }

    /** Comparação em tempo constante e sem diferenciar maiúsculas. */
    private boolean codigoConfere(String esperado, String informado) {
        if (esperado == null || informado == null) {
            return false;
        }
        byte[] a = esperado.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] b = informado.trim().toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }
}
