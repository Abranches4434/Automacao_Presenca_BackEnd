package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.dto.presenca.PresencaItemRequest;
import com.automacao.backend.application.dto.presenca.PresencaLoteRequest;
import com.automacao.backend.application.dto.presenca.PresencaResponse;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import com.automacao.backend.domain.service.RegrasPresencaService;
import com.automacao.backend.domain.service.FechamentoTurmaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * PUT /aulas/{aulaId}/presencas — lançamento manual em lote, upsert por (aula, matrícula), origem PROFESSOR
 * (RN-PRE-07…12). Cada criação/alteração gera LogAuditoria; itens sem mudança são ignorados.
 */
@AllArgsConstructor
@Service
public class LaunchPresencasUseCase {

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegrasPresencaService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final FechamentoTurmaService fechamentoTurmaService;

    @Transactional
    public List<PresencaResponse> execute(UUID aulaId, PresencaLoteRequest request) {
        Aula aula = aulaRepository.findByIdForUpdate(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        regras.validarAulaParaLancamento(aula, currentUser.isAdmin(), agora.toLocalDate());

        Set<UUID> ids = new HashSet<>();
        for (PresencaItemRequest item : request.itens()) {
            if (!ids.add(item.matriculaId())) {
                throw new InvalidDataException("A matrícula " + item.matriculaId() + " aparece mais de uma vez no lote.");
            }
        }

        Map<UUID, Matricula> matriculas = matriculaRepository.findAllById(ids).stream()
            .collect(Collectors.toMap(Matricula::getId, Function.identity()));
        Map<UUID, Presenca> existentes = presencaRepository.findByAulaId(aulaId).stream()
            .collect(Collectors.toMap(p -> p.getMatricula().getId(), Function.identity()));
        Usuario autor = usuarioRepository.getReferenceById(currentUser.usuarioId());

        List<Presenca> resultado = new ArrayList<>();
        for (PresencaItemRequest item : request.itens()) {
            Matricula matricula = matriculas.get(item.matriculaId());
            if (matricula == null) {
                throw new InvalidDataException("Matrícula não encontrada: " + item.matriculaId());
            }
            regras.validarMatricula(matricula, aula);

            Presenca presenca = existentes.get(matricula.getId());
            String justificativa = item.justificativa() != null ? item.justificativa().trim() : null;
            regras.validarTransicao(presenca != null ? presenca.getSituacao() : null, item.situacao(), justificativa);

            String justificativaEfetiva = item.situacao() == PresencaSituacao.JUSTIFICADA ? justificativa : null;
            if (presenca != null && presenca.getSituacao() == item.situacao()
                && Objects.equals(presenca.getJustificativa(), justificativaEfetiva)) {
                resultado.add(presenca); // nada mudou: sem escrita nem auditoria
                continue;
            }

            Map<String, Object> antes = presenca != null ? regras.snapshot(presenca) : null;
            if (presenca == null) {
                presenca = new Presenca();
                presenca.setAula(aula);
                presenca.setMatricula(matricula);
            }
            presenca.registrar(item.situacao(), PresencaOrigem.PROFESSOR, agora, autor, justificativa);
            presencaRepository.save(presenca);

            auditoriaService.registrar("Presenca", presenca.getId(),
                antes == null ? AcaoAuditoria.CRIACAO : AcaoAuditoria.ALTERACAO, antes, regras.snapshot(presenca));
            resultado.add(presenca);
        }

        // RN-PRE-07: alteração do ADMIN em turma encerrada recalcula o resultado das matrículas afetadas
        resultado.forEach(p -> fechamentoTurmaService.recalcularSeEncerrada(p.getMatricula()));

        return resultado.stream().map(PresencaResponse::fromEntity).toList();
    }
}
