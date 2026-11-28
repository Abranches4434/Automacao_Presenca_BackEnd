package com.automacao.backend.application.usecases.grade;

import com.automacao.backend.application.dto.grade.GradeSemanalResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.PeriodoLetivo;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.ProfessorRepository;
import com.automacao.backend.domain.service.PeriodoCorrenteService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Grade semanal do professor: horários ativos das turmas ativas que ele leciona no período (§8). */
@AllArgsConstructor
@Service
public class GetGradeSemanalProfessorUseCase {

    private final ProfessorRepository professorRepository;
    private final HorarioAulaRepository horarioAulaRepository;
    private final PeriodoCorrenteService periodoCorrenteService;

    @Transactional(readOnly = true)
    public GradeSemanalResponse execute(UUID professorId, UUID periodoLetivoId) {
        if (!professorRepository.existsById(professorId)) {
            throw new NotFoundException("Professor não encontrado.");
        }
        PeriodoLetivo periodo = periodoCorrenteService.resolver(periodoLetivoId);
        return GradeSemanalMontador.montar(periodo,
            horarioAulaRepository.findHorariosAtivosDoProfessor(professorId, periodo.getId(), TurmaSituacao.ativas()));
    }
}
