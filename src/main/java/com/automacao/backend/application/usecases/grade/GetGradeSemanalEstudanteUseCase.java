package com.automacao.backend.application.usecases.grade;

import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.EstudanteRepository;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.service.PeriodoCorrenteService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Grade semanal do aluno: matrículas ATIVA ⨝ horários ativos das turmas ativas do período (§5.14 / §8). */
@AllArgsConstructor
@Service
public class GetGradeSemanalEstudanteUseCase {

    private final EstudanteRepository estudanteRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final PeriodoCorrenteService periodoCorrenteService;

    @Transactional(readOnly = true)
    public GradeSemanalResponse execute(UUID estudanteId, UUID periodoLetivoId) {
        if (!estudanteRepository.existsById(estudanteId)) {
            throw new NotFoundException("Estudante não encontrado.");
        }
        PeriodoLetivo periodo = periodoCorrenteService.resolver(periodoLetivoId);
        return GradeSemanalMontador.montar(periodo,
            horarioAulaRepository.findHorariosAtivosDoEstudante(estudanteId, periodo.getId(), TurmaSituacao.ativas()));
    }
}
