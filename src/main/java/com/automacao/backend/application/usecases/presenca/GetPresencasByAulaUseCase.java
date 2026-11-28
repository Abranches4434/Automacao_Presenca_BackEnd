package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.dto.presenca.PresencaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class GetPresencasByAulaUseCase {

    private final AulaRepository aulaRepository;
    private final PresencaRepository presencaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional(readOnly = true)
    public List<PresencaResponse> execute(UUID aulaId) {
        Aula aula = aulaRepository.findById(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        return presencaRepository.findByAulaId(aulaId).stream()
            .map(PresencaResponse::fromEntity)
            .sorted(Comparator.comparing(p -> p.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();
    }
}
