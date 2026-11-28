package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.AbrirChamadaRequest;
import com.automacao.backend.application.dto.aula.AbrirChamadaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.service.ChamadaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RN-PRE-01/02: abre a chamada de uma aula AGENDADA, do dia (D-09), em turma EM_ANDAMENTO.
 * Gera o código e a expiração; o código só é devolvido aqui, ao professor/ADMIN (RN-PRE-05).
 */
@AllArgsConstructor
@Service
public class OpenChamadaUseCase {

    private final AulaRepository aulaRepository;
    private final ChamadaService chamadaService;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AcademicoProperties academicoProperties;
    private final Clock clock;

    @Transactional
    public AbrirChamadaResponse execute(UUID aulaId, AbrirChamadaRequest request) {
        Aula aula = aulaRepository.findByIdForUpdate(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        int duracao = validate(aula, request, agora);

        aula.setStatus(AulaStatus.CHAMADA_ABERTA);
        aula.setCodigoChamada(chamadaService.gerarCodigo());
        aula.setChamadaAbertaEm(agora);
        aula.setChamadaExpiraEm(agora.plusMinutes(duracao));
        aulaRepository.save(aula);

        return new AbrirChamadaResponse(aula.getId(), aula.getCodigoChamada(), aula.getChamadaExpiraEm());
    }

    private int validate(Aula aula, AbrirChamadaRequest request, LocalDateTime agora) {
        if (aula.isCancelada()) {
            throw new BusinessRuleException("Não é possível abrir chamada de aula cancelada.");
        }
        if (aula.getTurma().getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("A chamada só pode ser aberta em turma EM_ANDAMENTO.");
        }
        if (aula.getStatus() == AulaStatus.CHAMADA_ABERTA) {
            throw new BusinessRuleException("A chamada desta aula já está aberta.");
        }
        if (aula.getStatus() == AulaStatus.ENCERRADA) {
            throw new BusinessRuleException("A chamada desta aula já foi encerrada; a reabertura é feita pelo administrador.");
        }
        if (!aula.getData().equals(agora.toLocalDate())) {
            throw new BusinessRuleException("A chamada online só pode ser aberta no dia da aula; use o lançamento manual para outras datas.");
        }
        int duracao = request != null && request.duracaoMinutos() != null
            ? request.duracaoMinutos()
            : academicoProperties.getChamada().getDuracaoPadraoMinutos();
        if (duracao > aula.getDuracaoMinutos()) {
            throw new BusinessRuleException(String.format(
                "A janela de check-in (%d min) não pode exceder a duração da aula (%d min).", duracao, aula.getDuracaoMinutos()));
        }
        return duracao;
    }
}
