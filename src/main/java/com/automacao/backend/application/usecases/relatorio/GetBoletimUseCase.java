package com.automacao.backend.application.usecases.relatorio;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.nota.NotasMatriculaResponse.NotaDetalhe;
import com.automacao.backend.application.dto.periodoletivo.PeriodoLetivoShortResponse;
import com.automacao.backend.application.dto.relatorio.BoletimResponse;
import com.automacao.backend.application.dto.relatorio.BoletimResponse.ItemBoletim;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Estudante;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.FrequenciaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.MediaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.NotaAvaliacao;
import com.automacao.backend.domain.service.CalculoAcademicoService.RegistroFrequencia;
import com.automacao.backend.domain.service.PeriodoCorrenteService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** GET /estudantes/{id}/boletim e /me/boletim (§8). Período omitido = período corrente. */
@AllArgsConstructor
@Service
public class GetBoletimUseCase {

    private static final List<MatriculaSituacao> NO_BOLETIM = List.of(
        MatriculaSituacao.ATIVA, MatriculaSituacao.TRANCADA,
        MatriculaSituacao.APROVADO, MatriculaSituacao.REPROVADO_NOTA, MatriculaSituacao.REPROVADO_FALTA);

    private final EstudanteRepository estudanteRepository;
    private final MatriculaRepository matriculaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final PresencaRepository presencaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final PeriodoCorrenteService periodoCorrenteService;

    @Transactional(readOnly = true)
    public BoletimResponse execute(UUID estudanteId, UUID periodoLetivoId) {
        Estudante estudante = estudanteRepository.findById(estudanteId)
            .orElseThrow(() -> new NotFoundException("Estudante não encontrado."));
        PeriodoLetivo periodo = periodoCorrenteService.resolver(periodoLetivoId);

        List<ItemBoletim> itens = matriculaRepository
            .findByEstudanteIdAndTurmaPeriodoLetivoIdAndSituacaoIn(estudanteId, periodo.getId(), NO_BOLETIM).stream()
            .map(this::item)
            .sorted(Comparator.comparing(ItemBoletim::disciplinaNome, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
            .toList();

        return new BoletimResponse(EstudanteResumoResponse.fromEntity(estudante), PeriodoLetivoShortResponse.fromEntity(periodo), itens);
    }

    private ItemBoletim item(Matricula m) {
        List<Avaliacao> avaliacoes = avaliacaoRepository.findByTurmaIdOrdenadas(m.getTurma().getId());
        Map<UUID, BigDecimal> valores = notaRepository.findByMatriculaId(m.getId()).stream()
            .collect(Collectors.toMap(n -> n.getAvaliacao().getId(), Nota::getValor));
        List<RegistroFrequencia> registros = presencaRepository.findByMatriculaId(m.getId()).stream()
            .filter(p -> p.getAula().getStatus() == AulaStatus.ENCERRADA)
            .map(p -> new RegistroFrequencia(p.getAula().getDuracaoMinutos(), p.getSituacao()))
            .toList();

        MediaCalculada media = calculoAcademicoService.calcularMedia(avaliacoes.stream()
            .map(a -> new NotaAvaliacao(a.getPeso(), a.getNotaMaxima(), valores.get(a.getId())))
            .toList());
        FrequenciaCalculada frequencia = calculoAcademicoService.calcularFrequencia(registros, m.getTurma().getDisciplina().getCargaHoraria());

        boolean encerrada = m.getSituacao().isResultado();
        return new ItemBoletim(
            m.getId(),
            m.getTurma().getId(),
            m.getTurma().getCodigo(),
            m.getTurma().getDisciplina().getCodigo(),
            m.getTurma().getDisciplina().getNome(),
            m.getSituacao(),
            avaliacoes.stream()
                .map(a -> new NotaDetalhe(a.getId(), a.getNome(), a.getTipo(), a.getData(), a.getPeso(), a.getNotaMaxima(), valores.get(a.getId())))
                .toList(),
            media.mediaParcial(),
            encerrada ? m.getMediaFinal() : media.mediaFinal(),
            frequencia.frequenciaParcial(),
            encerrada ? m.getFrequenciaFinal() : frequencia.frequenciaMaximaAtingivel()
        );
    }
}
