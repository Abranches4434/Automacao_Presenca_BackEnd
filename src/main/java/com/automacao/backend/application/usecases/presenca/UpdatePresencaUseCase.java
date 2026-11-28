package com.automacao.backend.application.usecases.presenca;

import com.automacao.backend.application.dto.presenca.PresencaUpdateRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import com.automacao.backend.domain.service.RegrasPresencaService;
import com.automacao.backend.domain.service.FechamentoTurmaService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/** PATCH /presencas/{id} — ajuste ou justificativa (RN-PRE-09), auditado (RN-PRE-12). */
@AllArgsConstructor
@Service
public class UpdatePresencaUseCase {

    private final PresencaRepository presencaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegrasPresencaService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final FechamentoTurmaService fechamentoTurmaService;

    @Transactional
    public void execute(UUID id, PresencaUpdateRequest request) {
        Presenca presenca = presencaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Presença não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(presenca.getAula().getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        regras.validarAulaParaLancamento(presenca.getAula(), currentUser.isAdmin(), agora.toLocalDate());
        String justificativa = request.justificativa() != null ? request.justificativa().trim() : null;
        regras.validarTransicao(presenca.getSituacao(), request.situacao(), justificativa);

        Map<String, Object> antes = regras.snapshot(presenca);
        presenca.registrar(request.situacao(), PresencaOrigem.PROFESSOR, agora,
            usuarioRepository.getReferenceById(currentUser.usuarioId()), justificativa);
        presencaRepository.save(presenca);

        auditoriaService.registrar("Presenca", presenca.getId(), AcaoAuditoria.ALTERACAO, antes, regras.snapshot(presenca));
        fechamentoTurmaService.recalcularSeEncerrada(presenca.getMatricula());
    }
}
