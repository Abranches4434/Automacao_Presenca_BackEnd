package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AbrirChamadaRequest;
import com.automacao.backend.application.dto.aula.AbrirChamadaResponse;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.service.ChamadaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * ENCERRADA → CHAMADA_ABERTA (somente ADMIN, auditado — §5.7). As faltas automáticas já registradas são mantidas;
 * um check-in válido as converte em PRESENTE.
 */
@AllArgsConstructor
@Service
public class ReopenChamadaUseCase {

    private final AulaRepository aulaRepository;
    private final ChamadaService chamadaService;
    private final AuditoriaService auditoriaService;
    private final AcademicoProperties academicoProperties;
    private final Clock clock;

    @Transactional
    public AbrirChamadaResponse execute(UUID aulaId, AbrirChamadaRequest request) {
        Aula aula = aulaRepository.findByIdForUpdate(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));

        if (aula.getStatus() != AulaStatus.ENCERRADA) {
            throw new BusinessRuleException("Somente chamadas encerradas podem ser reabertas.");
        }
        if (aula.getTurma().getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("A chamada só pode ser reaberta em turma EM_ANDAMENTO.");
        }

        int duracao = request != null && request.duracaoMinutos() != null
            ? request.duracaoMinutos()
            : academicoProperties.getChamada().getDuracaoPadraoMinutos();
        LocalDateTime agora = LocalDateTime.now(clock);

        aula.setStatus(AulaStatus.CHAMADA_ABERTA);
        aula.setCodigoChamada(chamadaService.gerarCodigo());
        aula.setChamadaAbertaEm(agora);
        aula.setChamadaExpiraEm(agora.plusMinutes(duracao));
        aulaRepository.save(aula);

        auditoriaService.registrar("Aula", aula.getId(), AcaoAuditoria.REABERTURA,
            Map.of("status", AulaStatus.ENCERRADA),
            Map.of("status", AulaStatus.CHAMADA_ABERTA, "expiraEm", aula.getChamadaExpiraEm().toString()));

        return new AbrirChamadaResponse(aula.getId(), aula.getCodigoChamada(), aula.getChamadaExpiraEm());
    }
}
