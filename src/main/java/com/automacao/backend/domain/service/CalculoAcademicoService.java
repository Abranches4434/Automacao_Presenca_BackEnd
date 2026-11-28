package com.automacao.backend.domain.service;

import com.automacao.backend.config.AcademicoProperties;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaSituacao;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/**
 * Fórmulas acadêmicas (§5.14) — sem I/O; recebe os dados já filtrados e devolve o resultado.
 * Frequência é calculada em <b>minutos</b> (RN-PRE-13): cada bloco de aula conta pela sua duração.
 */
@AllArgsConstructor
@Service
public class CalculoAcademicoService {

    private static final BigDecimal CEM = new BigDecimal("100");

    private final AcademicoProperties academicoProperties;

    /**
     * @param registros        presenças da matrícula em aulas ENCERRADAS e não canceladas (aulas sem registro —
     *                         p.ex. período em que a matrícula esteve trancada — não entram)
     * @param cargaHorariaHoras carga horária da disciplina, em horas (D-01: denominador da frequência final)
     */
    public FrequenciaCalculada calcularFrequencia(Collection<RegistroFrequencia> registros, int cargaHorariaHoras) {
        boolean justificadaContaPresente = academicoProperties.isJustificadaContaComoPresente();
        int presentes = 0;
        int ausentes = 0;
        int justificados = 0;

        for (RegistroFrequencia r : registros) {
            switch (r.situacao()) {
                case PRESENTE -> presentes += r.duracaoMinutos();
                case AUSENTE -> ausentes += r.duracaoMinutos();
                case JUSTIFICADA -> justificados += r.duracaoMinutos();
            }
        }

        int minutosComoPresenca = presentes + (justificadaContaPresente ? justificados : 0);
        int minutosDeFalta = ausentes + (justificadaContaPresente ? 0 : justificados);

        BigDecimal parcial = percentual(minutosComoPresenca, minutosComoPresenca + minutosDeFalta);
        BigDecimal maximaAtingivel = frequenciaFinal(minutosDeFalta, cargaHorariaHoras);

        BigDecimal minima = academicoProperties.getFrequenciaMinima();
        boolean emRisco = (parcial != null && parcial.compareTo(minima) < 0)
            || (maximaAtingivel != null && maximaAtingivel.compareTo(minima) < 0);

        return new FrequenciaCalculada(presentes, ausentes, justificados, minutosDeFalta, parcial, maximaAtingivel, emRisco);
    }

    /**
     * Frequência final (§5.14): {@code 1 − minutosDeFalta / (cargaHoraria × 60)}, em %, 2 casas, HALF_UP, mínimo 0.
     * Durante o semestre equivale à frequência máxima ainda atingível.
     */
    public BigDecimal frequenciaFinal(int minutosDeFalta, int cargaHorariaHoras) {
        int totalMinutos = cargaHorariaHoras * 60;
        if (totalMinutos <= 0) {
            return null;
        }
        BigDecimal falta = percentual(minutosDeFalta, totalMinutos);
        BigDecimal resultado = CEM.subtract(falta);
        return resultado.signum() < 0 ? BigDecimal.ZERO.setScale(2) : resultado;
    }

    /**
     * Médias (§5.14), com a nota de cada avaliação normalizada para 0–10 ({@code valor / notaMaxima × 10}):
     * <ul>
     *   <li><b>parcial</b> = Σ(normalizada × peso) / Σ(peso das avaliações com nota) — exibida durante o semestre;</li>
     *   <li><b>final</b> = Σ(normalizada × peso) / 100 — avaliação sem nota conta 0.</li>
     * </ul>
     * Ambas com 2 casas, HALF_UP (D-16). Parcial é nula se nenhuma nota foi lançada.
     */
    public MediaCalculada calcularMedia(Collection<NotaAvaliacao> avaliacoes) {
        BigDecimal ponderada = BigDecimal.ZERO;
        BigDecimal pesosLancados = BigDecimal.ZERO;
        BigDecimal pesosTotais = BigDecimal.ZERO;

        for (NotaAvaliacao a : avaliacoes) {
            pesosTotais = pesosTotais.add(a.peso());
            if (a.valor() == null) {
                continue;
            }
            BigDecimal normalizada = a.valor().multiply(BigDecimal.TEN).divide(a.notaMaxima(), 10, RoundingMode.HALF_UP);
            ponderada = ponderada.add(normalizada.multiply(a.peso()));
            pesosLancados = pesosLancados.add(a.peso());
        }

        BigDecimal parcial = pesosLancados.signum() == 0 ? null : ponderada.divide(pesosLancados, 2, RoundingMode.HALF_UP);
        BigDecimal mediaFinal = ponderada.divide(CEM, 2, RoundingMode.HALF_UP);
        return new MediaCalculada(parcial, mediaFinal, pesosTotais.setScale(2, RoundingMode.HALF_UP));
    }

    /**
     * Resultado final (§5.14): frequência abaixo do mínimo → REPROVADO_FALTA (prevalece); senão média abaixo do
     * mínimo → REPROVADO_NOTA; senão APROVADO. Frequência nula (disciplina sem carga horária) não reprova por falta.
     */
    public MatriculaSituacao resultado(BigDecimal mediaFinal, BigDecimal frequenciaFinal) {
        if (frequenciaFinal != null && frequenciaFinal.compareTo(academicoProperties.getFrequenciaMinima()) < 0) {
            return MatriculaSituacao.REPROVADO_FALTA;
        }
        if (mediaFinal.compareTo(academicoProperties.getMediaMinima()) < 0) {
            return MatriculaSituacao.REPROVADO_NOTA;
        }
        return MatriculaSituacao.APROVADO;
    }

    /**
     * Coeficiente de rendimento (D-20): média final ponderada pela carga horária de todas as disciplinas cursadas
     * com resultado (aprovadas e reprovadas). Nulo se não houver nenhuma.
     */
    public BigDecimal coeficienteRendimento(Collection<DisciplinaCursada> cursadas) {
        BigDecimal soma = BigDecimal.ZERO;
        int cargaTotal = 0;
        for (DisciplinaCursada d : cursadas) {
            if (d.mediaFinal() == null || d.cargaHorariaHoras() <= 0) {
                continue;
            }
            soma = soma.add(d.mediaFinal().multiply(BigDecimal.valueOf(d.cargaHorariaHoras())));
            cargaTotal += d.cargaHorariaHoras();
        }
        return cargaTotal == 0 ? null : soma.divide(BigDecimal.valueOf(cargaTotal), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentual(int parte, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(parte).multiply(CEM).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    public record RegistroFrequencia(int duracaoMinutos, PresencaSituacao situacao) { }

    public record DisciplinaCursada(BigDecimal mediaFinal, int cargaHorariaHoras) { }

    /** {@code valor} nulo = nota ainda não lançada. */
    public record NotaAvaliacao(BigDecimal peso, BigDecimal notaMaxima, BigDecimal valor) { }

    /** @param somaPesos soma dos pesos das avaliações da turma (o fechamento exige 100 — §6.8) */
    public record MediaCalculada(BigDecimal mediaParcial, BigDecimal mediaFinal, BigDecimal somaPesos) { }

    /**
     * @param minutosDeFalta            ausências (+ justificadas, se elas não contam como presença)
     * @param frequenciaParcial         % sobre as aulas já encerradas; nulo se ainda não houve aula encerrada
     * @param frequenciaMaximaAtingivel % final se o aluno não faltar a mais nenhuma aula
     * @param emRisco                   RN-PRE-14: parcial ou máxima atingível abaixo da frequência mínima
     */
    public record FrequenciaCalculada(
        int minutosPresentes,
        int minutosAusentes,
        int minutosJustificados,
        int minutosDeFalta,
        BigDecimal frequenciaParcial,
        BigDecimal frequenciaMaximaAtingivel,
        boolean emRisco
    ) { }
}
