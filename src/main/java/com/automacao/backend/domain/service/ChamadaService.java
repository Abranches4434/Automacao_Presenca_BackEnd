package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.audit.AuditoriaService;
import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.enums.AcaoAuditoria;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Regras centrais da chamada (RN-PRE-02 / RN-PRE-06), reaproveitadas pelo encerramento manual, pelo job e pela F8. */
@AllArgsConstructor
@Service
public class ChamadaService {

    /** Sem caracteres ambíguos (0/O, 1/I/L) para facilitar a digitação pelo aluno. */
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AulaRepository aulaRepository;
    private final MatriculaRepository matriculaRepository;
    private final PresencaRepository presencaRepository;
    private final AuditoriaService auditoriaService;
    private final AcademicoProperties academicoProperties;
    private final Clock clock;

    /** RN-PRE-02: código curto, aleatório (SecureRandom), com o tamanho configurado. */
    public String gerarCodigo() {
        int tamanho = academicoProperties.getChamada().getTamanhoCodigo();
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = 0; i < tamanho; i++) {
            sb.append(ALFABETO_CODIGO.charAt(RANDOM.nextInt(ALFABETO_CODIGO.length())));
        }
        return sb.toString();
    }

    /**
     * RN-PRE-06: para cada matrícula ATIVA da turma sem presença na aula, registra AUSENTE (origem SISTEMA),
     * respeitando a matrícula tardia (RN-MAT-12: aula anterior à matrícula não gera falta). Limpa o código e
     * marca a aula como ENCERRADA. A aula deve estar travada pelo chamador.
     *
     * @return quantidade de faltas automáticas registradas
     */
    @Transactional
    public int encerrar(Aula aula) {
        LocalDateTime agora = LocalDateTime.now(clock);
        Set<UUID> comPresenca = presencaRepository.findByAulaId(aula.getId()).stream()
            .map(p -> p.getMatricula().getId())
            .collect(Collectors.toSet());

        List<Presenca> faltas = new ArrayList<>();
        for (Matricula matricula : matriculaRepository.findByTurmaIdAndSituacao(aula.getTurma().getId(), MatriculaSituacao.ATIVA)) {
            if (comPresenca.contains(matricula.getId())
                || matricula.getMatriculadaEm().toLocalDate().isAfter(aula.getData())) {
                continue;
            }
            Presenca falta = new Presenca();
            falta.setAula(aula);
            falta.setMatricula(matricula);
            falta.registrar(PresencaSituacao.AUSENTE, PresencaOrigem.SISTEMA, agora, null, null);
            faltas.add(falta);
        }
        presencaRepository.saveAll(faltas);

        aula.setStatus(AulaStatus.ENCERRADA);
        aula.setCodigoChamada(null);
        aulaRepository.save(aula);
        return faltas.size();
    }

    public List<UUID> idsChamadasExpiradas() {
        LocalDateTime limite = LocalDateTime.now(clock)
            .minusMinutes(academicoProperties.getChamada().getEncerramentoAutomaticoAposMinutos());
        return aulaRepository.findIdsChamadasExpiradas(limite);
    }

    /** Usado pelo job: cada aula em sua própria transação, para uma falha não desfazer as demais. */
    @Transactional
    public void encerrarExpirada(UUID aulaId) {
        aulaRepository.findByIdForUpdate(aulaId)
            .filter(aula -> aula.getStatus() == AulaStatus.CHAMADA_ABERTA)
            .ifPresent(aula -> {
                int faltas = encerrar(aula);
                auditoriaService.registrar("Aula", aula.getId(), AcaoAuditoria.ENCERRAMENTO, null,
                    Map.of("origem", "ENCERRAMENTO_AUTOMATICO", "faltasRegistradas", faltas));
            });
    }
}
