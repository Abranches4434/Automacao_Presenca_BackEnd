package com.automacao.backend.application.usecases.nota;

import com.automacao.backend.application.dto.nota.NotaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** GET /avaliacoes/{id}/notas — ADMIN ou professor da turma (RN-NOT-07: estudante usa /me/matriculas/{id}/notas). */
@AllArgsConstructor
@Service
public class GetNotasByAvaliacaoUseCase {

    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;

    @Transactional(readOnly = true)
    public List<NotaResponse> execute(UUID avaliacaoId) {
        Avaliacao avaliacao = avaliacaoRepository.findById(avaliacaoId)
            .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(avaliacao.getTurma());

        return notaRepository.findByAvaliacaoId(avaliacaoId).stream()
            .map(NotaResponse::fromEntity)
            .sorted(Comparator.comparing(n -> n.estudante().nome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();
    }
}
