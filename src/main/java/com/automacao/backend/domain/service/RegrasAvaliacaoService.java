package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Regras de avaliação e nota (RN-AVA-01…05, RN-NOT-01…05), compartilhadas pelos use cases. */
@AllArgsConstructor
@Service
public class RegrasAvaliacaoService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final AvaliacaoRepository avaliacaoRepository;

    /** RN-AVA-01: avaliações só são criadas/editadas/excluídas em turma ABERTA ou EM_ANDAMENTO. */
    public void validarTurmaEditavel(Turma turma) {
        if (!turma.getSituacao().isAtiva()) {
            throw new BusinessRuleException(String.format(
                "Turma com situação '%s' não permite alterar avaliações.", turma.getSituacao()));
        }
    }

    /** RN-AVA-02: peso em (0, 100] e soma dos pesos da turma ≤ 100. Chamar com a turma travada. */
    public void validarPeso(UUID turmaId, BigDecimal peso, UUID ignoreAvaliacaoId) {
        BigDecimal demais = avaliacaoRepository.somaPesos(turmaId, ignoreAvaliacaoId);
        BigDecimal total = demais.add(peso);
        if (total.compareTo(CEM) > 0) {
            throw new BusinessRuleException(String.format(
                "A soma dos pesos da turma ficaria em %s%% (máximo 100%%). Disponível: %s%%.",
                total.stripTrailingZeros().toPlainString(), CEM.subtract(demais).stripTrailingZeros().toPlainString()));
        }
    }

    /**
     * RN-NOT-03: lançamento em turma EM_ANDAMENTO; após o encerramento, apenas ADMIN (com auditoria e
     * recálculo do fechamento). Turma ABERTA ou CANCELADA não recebe notas.
     */
    public void validarTurmaParaNota(Turma turma, boolean admin) {
        if (turma.getSituacao() == TurmaSituacao.EM_ANDAMENTO) {
            return;
        }
        if (turma.getSituacao() == TurmaSituacao.ENCERRADA) {
            if (admin) {
                return;
            }
            throw new BusinessRuleException("Turma encerrada: apenas o administrador pode alterar notas.");
        }
        throw new BusinessRuleException(String.format(
            "Turma com situação '%s' não aceita lançamento de notas.", turma.getSituacao()));
    }

    /** RN-NOT-05 (D: padrão ativado): não lançar nota de avaliação com data futura. */
    public void validarDataAvaliacao(Avaliacao avaliacao, LocalDate hoje) {
        if (avaliacao.getData() != null && avaliacao.getData().isAfter(hoje)) {
            throw new BusinessRuleException(String.format(
                "A avaliação '%s' está marcada para %s; a nota só pode ser lançada a partir dessa data.",
                avaliacao.getNome(), avaliacao.getData()));
        }
    }

    /** RN-NOT-01: 0 ≤ valor ≤ notaMaxima, normalizado para 2 casas (HALF_UP). */
    public BigDecimal normalizarValor(BigDecimal valor, Avaliacao avaliacao) {
        BigDecimal v = valor.setScale(2, RoundingMode.HALF_UP);
        if (v.signum() < 0 || v.compareTo(avaliacao.getNotaMaxima()) > 0) {
            throw new InvalidDataException(String.format(
                "A nota deve estar entre 0 e %s.", avaliacao.getNotaMaxima().stripTrailingZeros().toPlainString()));
        }
        return v;
    }

    /** RN-NOT-02: matrícula da mesma turma da avaliação e vigente (ou com resultado, se a turma já foi encerrada). */
    public void validarMatricula(Matricula matricula, Avaliacao avaliacao) {
        if (!matricula.getTurma().getId().equals(avaliacao.getTurma().getId())) {
            throw new InvalidDataException("A matrícula informada não pertence à turma da avaliação.");
        }
        boolean vigente = matricula.getSituacao() == MatriculaSituacao.ATIVA
            || (avaliacao.getTurma().getSituacao() == TurmaSituacao.ENCERRADA && matricula.getSituacao().isResultado());
        if (!vigente) {
            throw new InvalidDataException(String.format(
                "Matrícula com situação '%s' não aceita lançamento de nota.", matricula.getSituacao()));
        }
    }

    public Map<String, Object> snapshot(Nota nota) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("avaliacaoId", nota.getAvaliacao().getId());
        dados.put("matriculaId", nota.getMatricula().getId());
        dados.put("valor", nota.getValor());
        return dados;
    }

    public Map<String, Object> snapshot(Avaliacao avaliacao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", avaliacao.getNome());
        dados.put("tipo", avaliacao.getTipo());
        dados.put("peso", avaliacao.getPeso());
        dados.put("notaMaxima", avaliacao.getNotaMaxima());
        dados.put("data", avaliacao.getData() != null ? avaliacao.getData().toString() : null);
        return dados;
    }
}
