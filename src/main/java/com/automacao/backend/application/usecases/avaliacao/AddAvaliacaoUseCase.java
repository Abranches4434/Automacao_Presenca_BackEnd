package com.automacao.backend.application.usecases.avaliacao;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoRequest;
import com.automacao.backend.application.dto.avaliacao.AvaliacaoResponse;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.RegrasAvaliacaoService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.util.UUID;

/** RN-AVA-01…03. A turma é travada para que duas criações concorrentes não estourem a soma de pesos. */
@AllArgsConstructor
@Service
public class AddAvaliacaoUseCase {

    private final TurmaRepository turmaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final MatriculaRepository matriculaRepository;
    private final RegrasAvaliacaoService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AcademicoProperties academicoProperties;

    @Transactional
    public AvaliacaoResponse execute(UUID turmaId, AvaliacaoRequest request) {
        Turma turma = turmaRepository.findByIdForUpdate(turmaId)
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);
        regras.validarTurmaEditavel(turma);

        String nome = request.nome().trim();
        if (avaliacaoRepository.existsByTurmaIdAndNomeIgnoreCase(turmaId, nome)) {
            throw new DataAlreadyRegistered(String.format("Já existe uma avaliação '%s' nesta turma.", nome));
        }
        regras.validarPeso(turmaId, request.peso(), null);

        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setTurma(turma);
        avaliacao.setNome(nome);
        avaliacao.setTipo(request.tipo());
        avaliacao.setPeso(request.peso().setScale(2, RoundingMode.HALF_UP));
        avaliacao.setNotaMaxima((request.notaMaxima() != null ? request.notaMaxima() : academicoProperties.getNotaMaximaPadrao())
            .setScale(2, RoundingMode.HALF_UP));
        avaliacao.setData(request.data());
        avaliacao.setDescricao(request.descricao() != null && !request.descricao().isBlank() ? request.descricao().trim() : null);
        avaliacaoRepository.save(avaliacao);

        return AvaliacaoResponse.fromEntity(avaliacao, 0,
            matriculaRepository.countByTurmaIdAndSituacao(turmaId, MatriculaSituacao.ATIVA));
    }
}
