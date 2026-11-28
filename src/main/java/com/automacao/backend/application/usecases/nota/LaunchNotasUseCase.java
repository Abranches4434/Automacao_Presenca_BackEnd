package com.automacao.backend.application.usecases.nota;

import com.automacao.backend.application.dto.nota.NotaItemRequest;
import com.automacao.backend.application.dto.nota.NotaLoteRequest;
import com.automacao.backend.application.dto.nota.NotaResponse;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import com.automacao.backend.domain.service.RegrasAvaliacaoService;
import com.automacao.backend.domain.service.FechamentoTurmaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * PUT /avaliacoes/{avaliacaoId}/notas — lançamento em lote, upsert por (matrícula, avaliação) (RN-NOT-01…06).
 * Cada criação/alteração é auditada com valor antes/depois; itens sem mudança são ignorados.
 */
@AllArgsConstructor
@Service
public class LaunchNotasUseCase {

    private final AvaliacaoRepository avaliacaoRepository;
    private final MatriculaRepository matriculaRepository;
    private final NotaRepository notaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegrasAvaliacaoService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final FechamentoTurmaService fechamentoTurmaService;

    @Transactional
    public List<NotaResponse> execute(UUID avaliacaoId, NotaLoteRequest request) {
        Avaliacao avaliacao = avaliacaoRepository.findById(avaliacaoId)
            .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(avaliacao.getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        regras.validarTurmaParaNota(avaliacao.getTurma(), currentUser.isAdmin());
        regras.validarDataAvaliacao(avaliacao, agora.toLocalDate());

        Set<UUID> ids = new HashSet<>();
        for (NotaItemRequest item : request.itens()) {
            if (!ids.add(item.matriculaId())) {
                throw new InvalidDataException("A matrícula " + item.matriculaId() + " aparece mais de uma vez no lote.");
            }
        }

        Map<UUID, Matricula> matriculas = matriculaRepository.findAllById(ids).stream()
            .collect(Collectors.toMap(Matricula::getId, Function.identity()));
        Map<UUID, Nota> existentes = notaRepository.findByAvaliacaoId(avaliacaoId).stream()
            .collect(Collectors.toMap(n -> n.getMatricula().getId(), Function.identity()));
        Usuario autor = usuarioRepository.getReferenceById(currentUser.usuarioId());

        List<Nota> resultado = new ArrayList<>();
        for (NotaItemRequest item : request.itens()) {
            Matricula matricula = matriculas.get(item.matriculaId());
            if (matricula == null) {
                throw new InvalidDataException("Matrícula não encontrada: " + item.matriculaId());
            }
            regras.validarMatricula(matricula, avaliacao);
            BigDecimal valor = regras.normalizarValor(item.valor(), avaliacao);

            Nota nota = existentes.get(matricula.getId());
            if (nota != null && nota.getValor().compareTo(valor) == 0) {
                resultado.add(nota);
                continue;
            }

            Map<String, Object> antes = nota != null ? regras.snapshot(nota) : null;
            if (nota == null) {
                nota = new Nota();
                nota.setMatricula(matricula);
                nota.setAvaliacao(avaliacao);
            }
            nota.setValor(valor);
            nota.setLancadaPor(autor);
            nota.setLancadaEm(agora);
            notaRepository.save(nota);

            auditoriaService.registrar("Nota", nota.getId(),
                antes == null ? AcaoAuditoria.CRIACAO : AcaoAuditoria.ALTERACAO, antes, regras.snapshot(nota));
            resultado.add(nota);
        }

        // RN-NOT-03: alteração do ADMIN em turma encerrada recalcula o resultado das matrículas afetadas
        resultado.forEach(n -> fechamentoTurmaService.recalcularSeEncerrada(n.getMatricula()));

        return resultado.stream().map(NotaResponse::fromEntity).toList();
    }
}
