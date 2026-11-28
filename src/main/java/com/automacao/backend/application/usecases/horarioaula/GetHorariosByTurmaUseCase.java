package com.automacao.backend.application.usecases.horarioaula;

import com.automacao.backend.application.dto.horarioaula.HorarioAulaResponse;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import com.automacao.backend.domain.repository.TurmaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@AllArgsConstructor
@Service
public class GetHorariosByTurmaUseCase {

    private final TurmaRepository turmaRepository;
    private final HorarioAulaRepository horarioAulaRepository;

    public List<HorarioAulaResponse> execute(UUID turmaId) {
        if (!turmaRepository.existsById(turmaId)) {
            throw new NotFoundException("Turma não encontrada.");
        }
        return horarioAulaRepository.findByTurmaIdAndStatusTrueOrderByDiaSemanaAscHoraInicioAsc(turmaId)
            .stream()
            .map(HorarioAulaResponse::fromEntity)
            .toList();
    }
}
