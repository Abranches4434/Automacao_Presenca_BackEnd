package com.automacao.backend.application.usecases.avaliacao;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaConsultaPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@AllArgsConstructor
@Service
public class GetAvaliacaoByIdUseCase {

    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final MatriculaRepository matriculaRepository;
    private final TurmaConsultaPolicy turmaConsultaPolicy;

    @Transactional(readOnly = true)
    public AvaliacaoResponse execute(UUID id) {
        Avaliacao avaliacao = avaliacaoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        turmaConsultaPolicy.assertPodeConsultar(avaliacao.getTurma());
        return AvaliacaoResponse.fromEntity(avaliacao,
            notaRepository.countByAvaliacaoId(id),
            matriculaRepository.countByTurmaIdAndSituacao(avaliacao.getTurma().getId(), MatriculaSituacao.ATIVA));
    }
}
