package com.automacao.backend.application.usecases.avaliacao;

import com.automacao.backend.application.dto.avaliacao.AvaliacaoRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.DataAlreadyRegistered;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import com.automacao.backend.domain.service.RegrasAvaliacaoService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;

/**
 * RN-AVA-04: com notas já lançadas, peso/nota máxima podem mudar desde que todas as notas continuem válidas
 * (valor ≤ nova nota máxima); a alteração é auditada e as médias passam a refletir o novo peso.
 */
@AllArgsConstructor
@Service
public class UpdateAvaliacaoUseCase {

    private final AvaliacaoRepository avaliacaoRepository;
    private final TurmaRepository turmaRepository;
    private final NotaRepository notaRepository;
    private final RegrasAvaliacaoService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final AcademicoProperties academicoProperties;

    @Transactional
    public void execute(UUID id, AvaliacaoRequest request) {
        Avaliacao avaliacao = avaliacaoRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        Turma turma = turmaRepository.findByIdForUpdate(avaliacao.getTurma().getId())
            .orElseThrow(() -> new NotFoundException("Turma não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(turma);
        regras.validarTurmaEditavel(turma);

        String nome = request.nome().trim();
        if (avaliacaoRepository.existsByTurmaIdAndNomeIgnoreCaseAndIdNot(turma.getId(), nome, id)) {
            throw new DataAlreadyRegistered(String.format("Já existe outra avaliação '%s' nesta turma.", nome));
        }
        BigDecimal peso = request.peso().setScale(2, RoundingMode.HALF_UP);
        BigDecimal notaMaxima = (request.notaMaxima() != null ? request.notaMaxima() : academicoProperties.getNotaMaximaPadrao())
            .setScale(2, RoundingMode.HALF_UP);
        regras.validarPeso(turma.getId(), peso, id);

        boolean temNotas = notaRepository.existsByAvaliacaoId(id);
        if (temNotas) {
            notaRepository.findMaiorValor(id)
                .filter(maior -> maior.compareTo(notaMaxima) > 0)
                .ifPresent(maior -> {
                    throw new BusinessRuleException(String.format(
                        "Já existe nota %s lançada; a nota máxima não pode ser menor que isso.", maior.toPlainString()));
                });
        }

        Map<String, Object> antes = regras.snapshot(avaliacao);
        avaliacao.setNome(nome);
        avaliacao.setTipo(request.tipo());
        avaliacao.setPeso(peso);
        avaliacao.setNotaMaxima(notaMaxima);
        avaliacao.setData(request.data());
        avaliacao.setDescricao(request.descricao() != null && !request.descricao().isBlank() ? request.descricao().trim() : null);
        avaliacaoRepository.save(avaliacao);

        if (temNotas) {
            auditoriaService.registrar("Avaliacao", avaliacao.getId(), AcaoAuditoria.ALTERACAO, antes, regras.snapshot(avaliacao));
        }
    }
}
