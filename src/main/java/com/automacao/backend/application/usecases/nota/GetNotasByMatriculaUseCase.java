package com.automacao.backend.application.usecases.nota;

import com.automacao.backend.application.dto.estudante.EstudanteResumoResponse;
import com.automacao.backend.application.dto.nota.NotasMatriculaResponse;
import com.automacao.backend.application.dto.nota.NotasMatriculaResponse.NotaDetalhe;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.MatriculaAccessPolicy;
import com.automacao.backend.domain.Avaliacao;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Nota;
import com.automacao.backend.domain.repository.AvaliacaoRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.NotaRepository;
import com.automacao.backend.domain.service.CalculoAcademicoService;
import com.automacao.backend.domain.service.CalculoAcademicoService.MediaCalculada;
import com.automacao.backend.domain.service.CalculoAcademicoService.NotaAvaliacao;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** GET /matriculas/{id}/notas e /me/matriculas/{id}/notas — ADMIN, professor da turma ou o próprio estudante (RN-NOT-07). */
@AllArgsConstructor
@Service
public class GetNotasByMatriculaUseCase {

    private final MatriculaRepository matriculaRepository;
    private final AvaliacaoRepository avaliacaoRepository;
    private final NotaRepository notaRepository;
    private final CalculoAcademicoService calculoAcademicoService;
    private final MatriculaAccessPolicy matriculaAccessPolicy;

    @Transactional(readOnly = true)
    public NotasMatriculaResponse execute(UUID matriculaId) {
        Matricula matricula = matriculaRepository.findById(matriculaId)
            .orElseThrow(() -> new NotFoundException("Matrícula não encontrada."));
        matriculaAccessPolicy.assertPodeVisualizar(matricula);

        Map<UUID, BigDecimal> valores = notaRepository.findByMatriculaId(matriculaId).stream()
            .collect(Collectors.toMap(n -> n.getAvaliacao().getId(), Nota::getValor));
        List<Avaliacao> avaliacoes = avaliacaoRepository.findByTurmaIdOrdenadas(matricula.getTurma().getId());

        List<NotaDetalhe> detalhes = avaliacoes.stream()
            .map(a -> new NotaDetalhe(a.getId(), a.getNome(), a.getTipo(), a.getData(), a.getPeso(), a.getNotaMaxima(),
                valores.get(a.getId())))
            .toList();
        MediaCalculada media = calculoAcademicoService.calcularMedia(avaliacoes.stream()
            .map(a -> new NotaAvaliacao(a.getPeso(), a.getNotaMaxima(), valores.get(a.getId())))
            .toList());

        return new NotasMatriculaResponse(
            matricula.getId(),
            EstudanteResumoResponse.fromEntity(matricula.getEstudante()),
            matricula.getTurma().getId(),
            matricula.getTurma().getDisciplina().getNome(),
            detalhes,
            media.somaPesos(),
            media.mediaParcial(),
            media.mediaFinal()
        );
    }
}
