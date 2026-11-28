package com.automacao.backend.application.usecases.ble;

import com.automacao.backend.application.dto.ble.DeteccaoBleRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleRequest;
import com.automacao.backend.application.dto.ble.DetectarPresencasBleResponse;
import com.automacao.backend.application.dto.ble.ResultadoDeteccaoBle;
import com.automacao.backend.application.dto.ble.ResultadoDeteccaoBleResponse;
import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.infrastructure.security.RateLimitService;
import com.automacao.backend.application.infrastructure.security.TokenBleHashService;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.TokenBeacon;
import com.automacao.backend.domain.Usuario;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.repository.TokenBeaconRepository;
import com.automacao.backend.domain.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@AllArgsConstructor
@Service
public class DetectarPresencasBleUseCase {

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final TokenBeaconRepository tokenBeaconRepository;
    private final UsuarioRepository usuarioRepository;
    private final TurmaAccessPolicy turmaAccessPolicy;
    private final AuditoriaService auditoriaService;
    private final CurrentUser currentUser;
    private final RateLimitService rateLimitService;
    private final TokenBleHashService hashService;
    private final AcademicoProperties properties;
    private final Clock clock;

    @Transactional
    public DetectarPresencasBleResponse execute(UUID aulaId, DetectarPresencasBleRequest request) {
        if (request.aulaId() != null && !request.aulaId().equals(aulaId)) {
            throw new BusinessRuleException("A aula do corpo da requisição difere da aula informada na URL.");
        }
        if (request.alunosDetectados().size() > properties.getBle().getMaxIdentificadoresPorRequisicao()) {
            throw new BusinessRuleException("Quantidade de identificadores acima do limite permitido.");
        }

        UUID autorId = currentUser.usuarioId();
        rateLimitService.checkAndConsume(
            "ble-deteccao:" + autorId + ":" + aulaId,
            properties.getBle().getMaxDeteccoesPorMinuto(),
            60
        );

        Aula aula = aulaRepository.findByIdForUpdate(aulaId)
            .orElseThrow(() -> new NotFoundException("Aula não encontrada."));
        turmaAccessPolicy.assertProfessorDaTurma(aula.getTurma());

        LocalDateTime agora = LocalDateTime.now(clock);
        validarAula(aula, agora);

        Usuario autor = usuarioRepository.getReferenceById(autorId);
        Set<UUID> identificadoresVistos = new HashSet<>();
        List<ResultadoDeteccaoBleResponse> resultados = new ArrayList<>();

        for (DeteccaoBleRequest deteccao : request.alunosDetectados()) {
            UUID identificador = deteccao.identificador();
            if (!identificadoresVistos.add(identificador)) {
                resultados.add(semIdentificacao(identificador, ResultadoDeteccaoBle.IDENTIFICADOR_REPETIDO,
                    "Identificador repetido no lote."));
                continue;
            }

            TokenBeacon token = tokenBeaconRepository.findByTokenHash(hashService.hash(identificador)).orElse(null);
            if (token == null) {
                resultados.add(semIdentificacao(identificador, ResultadoDeteccaoBle.TOKEN_INVALIDO,
                    "Identificador BLE não reconhecido."));
                continue;
            }
            if (token.getConsumidoEm() != null) {
                resultados.add(semIdentificacao(identificador, ResultadoDeteccaoBle.TOKEN_JA_USADO,
                    "Identificador BLE já foi utilizado."));
                continue;
            }
            if (!token.estaValido(agora)) {
                resultados.add(semIdentificacao(identificador, ResultadoDeteccaoBle.TOKEN_EXPIRADO,
                    "Identificador BLE expirado."));
                continue;
            }

            UUID estudanteId = token.getEstudante().getId();
            Matricula matricula = matriculaRepository.findForUpdateByEstudanteAndTurma(
                estudanteId, aula.getTurma().getId(), MatriculaSituacao.ATIVA).orElse(null);
            if (matricula == null || matricula.getMatriculadaEm().toLocalDate().isAfter(aula.getData())) {
                resultados.add(semIdentificacao(identificador, ResultadoDeteccaoBle.ALUNO_NAO_MATRICULADO,
                    "Estudante sem matrícula ativa na turma da aula."));
                continue;
            }

            Presenca existente = presencaRepository.findByAulaIdAndMatriculaId(aulaId, matricula.getId()).orElse(null);
            Map<String, Object> antes = existente == null ? null : snapshot(existente);
            AcaoAuditoria acao = existente == null ? AcaoAuditoria.CRIACAO : AcaoAuditoria.ALTERACAO;

            if (existente == null) {
                existente = new Presenca();
                existente.setAula(aula);
                existente.setMatricula(matricula);
            }
            existente.registrar(PresencaSituacao.PRESENTE, PresencaOrigem.BLE, agora, autor, null);
            presencaRepository.save(existente);
            token.consumir(aula, agora);
            tokenBeaconRepository.save(token);

            Map<String, Object> depois = snapshot(existente);
            depois.put("rssi", deteccao.rssi());
            auditoriaService.registrar("Presenca", existente.getId(), acao, antes, depois);

            ResultadoDeteccaoBle status = antes == null ? ResultadoDeteccaoBle.REGISTRADA : ResultadoDeteccaoBle.DUPLICADA;
            resultados.add(new ResultadoDeteccaoBleResponse(
                identificador,
                status,
                estudanteId,
                matricula.getEstudante().getUsuario().getNome(),
                status == ResultadoDeteccaoBle.REGISTRADA ? "Presença registrada via BLE." : "Presença já estava registrada."
            ));
        }

        return new DetectarPresencasBleResponse(resultados);
    }

    private void validarAula(Aula aula, LocalDateTime agora) {
        if (aula.isCancelada()) {
            throw new BusinessRuleException("Aula cancelada não aceita registro de presença.");
        }
        if (aula.getStatus() != AulaStatus.CHAMADA_ABERTA) {
            throw new BusinessRuleException("A chamada desta aula não está aberta.");
        }
        if (!aula.getData().equals(agora.toLocalDate())) {
            throw new BusinessRuleException("Só é possível registrar presença via BLE no dia da aula.");
        }
        if (aula.getTurma().getSituacao() != TurmaSituacao.EM_ANDAMENTO) {
            throw new BusinessRuleException("A turma não está em andamento.");
        }
        if (aula.getChamadaExpiraEm() == null || agora.isAfter(aula.getChamadaExpiraEm())) {
            throw new BusinessRuleException("O prazo da chamada expirou.");
        }
    }

    private ResultadoDeteccaoBleResponse semIdentificacao(UUID identificador, ResultadoDeteccaoBle status, String mensagem) {
        return new ResultadoDeteccaoBleResponse(identificador, status, null, null, mensagem);
    }

    private Map<String, Object> snapshot(Presenca presenca) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("aulaId", presenca.getAula().getId());
        dados.put("matriculaId", presenca.getMatricula().getId());
        dados.put("situacao", presenca.getSituacao());
        dados.put("origem", presenca.getOrigem());
        return dados;
    }
}
