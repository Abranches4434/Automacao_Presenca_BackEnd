package com.automacao.backend.application.usecases.nota;

import com.automacao.backend.application.dto.nota.NotaUpdateRequest;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.enums.AcaoAuditoria;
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
import java.util.Map;
import java.util.UUID;

/** PATCH /notas/{id} — edição auditada (RN-NOT-06); concorrência protegida por @Version (409). */
@AllArgsConstructor
@Service
public class UpdateNotaUseCase {

    private final NotaRepository notaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegrasAvaliacaoService regras;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final FechamentoTurmaService fechamentoTurmaService;

    @Transactional
    public void execute(UUID id, NotaUpdateRequest request) {
        Nota nota = notaRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Nota não encontrada."));
        Avaliacao avaliacao = nota.getAvaliacao();
        turmaAccessPolicy.assertProfessorDaTurma(avaliacao.getTurma());
        regras.validarTurmaParaNota(avaliacao.getTurma(), currentUser.isAdmin());

        BigDecimal valor = regras.normalizarValor(request.valor(), avaliacao);
        if (nota.getValor().compareTo(valor) == 0) {
            return;
        }

        Map<String, Object> antes = regras.snapshot(nota);
        nota.setValor(valor);
        nota.setLancadaPor(usuarioRepository.getReferenceById(currentUser.usuarioId()));
        nota.setLancadaEm(LocalDateTime.now(clock));
        notaRepository.save(nota);

        auditoriaService.registrar("Nota", nota.getId(), AcaoAuditoria.ALTERACAO, antes, regras.snapshot(nota));
        fechamentoTurmaService.recalcularSeEncerrada(nota.getMatricula());
    }
}
