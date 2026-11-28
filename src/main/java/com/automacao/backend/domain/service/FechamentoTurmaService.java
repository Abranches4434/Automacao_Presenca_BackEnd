package com.automacao.backend.domain.service;

import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService.MediaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.NotaAvaliacao;
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Passos 3–4 do fechamento (§6.8): calcula média final, frequência final e o resultado de cada matrícula,
 * e recalcula quando o ADMIN altera nota/presença de turma já encerrada (RN-NOT-03 / RN-PRE-07).
 */
@AllArgsConstructor
@Service
public class FechamentoTurmaService {

    private final MatriculaRepository matriculaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final PresencaRepository presencaRepository;
    private final CalculoAcademicoService calculoAcademicoService;

    /** Aplica o resultado a todas as matrículas ATIVA da turma. A turma deve estar travada pelo chamador. */
    @Transactional
    public List<Matricula> aplicarResultados(Turma turma) {
        List<Avaliacao> avaliacoes = avaliacaoRepository.findByTurmaIdOrdenadas(turma.getId());
        Map<UUID, Map<UUID, BigDecimal>> notasPorMatricula = notaRepository.findByAvaliacaoTurmaId(turma.getId()).stream()
            .collect(Collectors.groupingBy(n -> n.getMatricula().getId(),
                Collectors.toMap(n -> n.getAvaliacao().getId(), Nota::getValor)));
        Map<UUID, List<RegistroFrequencia>> registrosPorMatricula = presencaRepository.findByAulaTurmaId(turma.getId()).stream()
            .filter(p -> p.getAula().getStatus() == AulaStatus.ENCERRADA)
            .collect(Collectors.groupingBy(p -> p.getMatricula().getId(),
                Collectors.mapping(FechamentoTurmaService::registro, Collectors.toList())));

        int cargaHoraria = turma.getDisciplina().getCargaHoraria();
        List<Matricula> ativas = matriculaRepository.findByTurmaIdAndSituacao(turma.getId(), MatriculaSituacao.ATIVA);
        for (Matricula m : ativas) {
            aplicar(m, avaliacoes, notasPorMatricula.getOrDefault(m.getId(), Map.of()),
                registrosPorMatricula.getOrDefault(m.getId(), List.of()), cargaHoraria);
        }
        matriculaRepository.saveAll(ativas);
        return ativas;
    }

    /** Recalcula uma matrícula com resultado quando a turma já está encerrada; caso contrário não faz nada. */
    @Transactional
    public void recalcularSeEncerrada(Matricula matricula) {
        Turma turma = matricula.getTurma();
        if (turma.getSituacao() != TurmaSituacao.ENCERRADA || !matricula.getSituacao().isResultado()) {
            return;
        }
        Map<UUID, BigDecimal> notas = notaRepository.findByMatriculaId(matricula.getId()).stream()
            .collect(Collectors.toMap(n -> n.getAvaliacao().getId(), Nota::getValor));
        List<RegistroFrequencia> registros = presencaRepository.findByMatriculaId(matricula.getId()).stream()
            .filter(p -> p.getAula().getStatus() == AulaStatus.ENCERRADA)
            .map(FechamentoTurmaService::registro)
            .toList();
        aplicar(matricula, avaliacaoRepository.findByTurmaIdOrdenadas(turma.getId()), notas, registros,
            turma.getDisciplina().getCargaHoraria());
        matriculaRepository.save(matricula);
    }

    private void aplicar(Matricula m, Collection<Avaliacao> avaliacoes, Map<UUID, BigDecimal> notas,
                         List<RegistroFrequencia> registros, int cargaHoraria) {
        MediaCalculada media = calculoAcademicoService.calcularMedia(avaliacoes.stream()
            .map(a -> new NotaAvaliacao(a.getPeso(), a.getNotaMaxima(), notas.get(a.getId())))
            .toList());
        BigDecimal frequenciaFinal = calculoAcademicoService.frequenciaFinal(
            calculoAcademicoService.calcularFrequencia(registros, cargaHoraria).minutosDeFalta(), cargaHoraria);

        m.setMediaFinal(media.mediaFinal());
        m.setFrequenciaFinal(frequenciaFinal);
        m.setSituacao(calculoAcademicoService.resultado(media.mediaFinal(), frequenciaFinal));
    }

    private static RegistroFrequencia registro(Presenca p) {
        return new RegistroFrequencia(p.getAula().getDuracaoMinutos(), p.getSituacao());
    }
}
