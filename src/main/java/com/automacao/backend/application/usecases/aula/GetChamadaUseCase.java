package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.dto.aula.ChamadaResponse;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.repository.AulaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/** Consulta do código da chamada aberta — professor responsável ou ADMIN. */
@AllArgsConstructor
@Service
public class GetChamadaUseCase {

    private final AulaRepository aulaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ChamadaResponse execute(UUID aulaId) {
        Aula aula = aulaRepository.findById(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        boolean semChamada = aula.getStatus() != AulaStatus.CHAMADA_ABERTA
            || aula.getCodigoChamada() == null
            || aula.getChamadaExpiraEm() == null
            || agora.isAfter(aula.getChamadaExpiraEm());
        if (semChamada) {
            throw new BusinessRuleException("Não há chamada aberta para esta aula.");
        }

        return new ChamadaResponse(aula.getCodigoChamada(), aula.getChamadaExpiraEm());
    }
}
