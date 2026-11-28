package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.InvalidDataException;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Regras do lançamento manual e do ajuste de presença (RN-PRE-07…11), compartilhadas pelos use cases. */
@Service
public class RegrasPresencaService {

    /**
     * RN-PRE-07 / RN-PRE-11: aula não cancelada, já ocorrida (data ≤ hoje) e turma não cancelada.
     * Turma ENCERRADA só aceita alteração pelo ADMIN (com auditoria).
     */
    public void validarAulaParaLancamento(Aula aula, boolean admin, LocalDate hoje) {
        if (aula.isCancelada()) {
            throw new BusinessRuleException("Aula cancelada não aceita presença.");
        }
        if (aula.getData().isAfter(hoje)) {
            throw new BusinessRuleException("Não é possível lançar presença em aula futura.");
        }
        Turma turma = aula.getTurma();
        if (turma.getSituacao() == TurmaSituacao.CANCELADA || turma.getSituacao() == TurmaSituacao.ABERTA) {
            throw new BusinessRuleException(String.format(
                "Turma com situação '%s' não aceita lançamento de presença.", turma.getSituacao()));
        }
        if (turma.getSituacao() == TurmaSituacao.ENCERRADA && !admin) {
            throw new BusinessRuleException("Turma encerrada: apenas o administrador pode alterar presenças.");
        }
    }

    /** RN-PRE-08 / RN-MAT-12: a matrícula é da turma da aula, está vigente e já existia na data da aula. */
    public void validarMatricula(Matricula matricula, Aula aula) {
        if (!matricula.getTurma().getId().equals(aula.getTurma().getId())) {
            throw new InvalidDataException("A matrícula informada não pertence à turma da aula.");
        }
        boolean vigente = matricula.getSituacao() == MatriculaSituacao.ATIVA
            || (aula.getTurma().getSituacao() == TurmaSituacao.ENCERRADA && matricula.getSituacao().isResultado());
        if (!vigente) {
            throw new InvalidDataException(String.format(
                "Matrícula com situação '%s' não aceita lançamento de presença.", matricula.getSituacao()));
        }
        if (matricula.getMatriculadaEm().toLocalDate().isAfter(aula.getData())) {
            throw new InvalidDataException("A aula é anterior à matrícula do estudante (matrícula tardia).");
        }
    }

    /** RN-PRE-09: justificativa obrigatória; só se justifica uma ausência já registrada. */
    public void validarTransicao(PresencaSituacao atual, PresencaSituacao nova, String justificativa) {
        if (nova != PresencaSituacao.JUSTIFICADA) {
            return;
        }
        if (justificativa == null || justificativa.isBlank()) {
            throw new InvalidDataException("A justificativa é obrigatória para presença JUSTIFICADA.");
        }
        if (atual != PresencaSituacao.AUSENTE && atual != PresencaSituacao.JUSTIFICADA) {
            throw new BusinessRuleException("Só é possível justificar uma ausência já registrada.");
        }
    }

    /** Snapshot sem dados sensíveis para a auditoria (RN-PRE-12). */
    public Map<String, Object> snapshot(Presenca p) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("aulaId", p.getAula().getId());
        dados.put("matriculaId", p.getMatricula().getId());
        dados.put("situacao", p.getSituacao());
        dados.put("origem", p.getOrigem());
        dados.put("justificativa", p.getJustificativa());
        return dados;
    }
}
