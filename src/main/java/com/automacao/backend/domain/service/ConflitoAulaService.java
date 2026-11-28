package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.domain.enums.TurmaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * RN-AUL-05: conflitos de aulas datadas (reposição/extra) com outras aulas do professor ou da sala na mesma data.
 * Considera apenas aulas já materializadas (geradas) e não canceladas, de turmas ativas.
 */
@AllArgsConstructor
@Service
public class ConflitoAulaService {

    private final AulaRepository aulaRepository;

    public void validarConflitos(
        UUID professorId,
        LocalDate data,
        LocalTime inicio,
        LocalTime fim,
        String sala,
        UUID ignoreTurmaId,
        UUID ignoreAulaId
    ) {
        if (!fim.isAfter(inicio)) {
            throw new BusinessRuleException("A hora de fim deve ser estritamente posterior à hora de início.");
        }

        if (aulaRepository.existsConflitoProfessorNaData(
            professorId, TurmaSituacao.ativas(), data, inicio, fim, ignoreTurmaId, ignoreAulaId
        )) {
            throw new BusinessRuleException("O professor já possui outra aula com horário conflitante nesta data.");
        }

        if (sala != null && !sala.isBlank()
            && aulaRepository.existsConflitoSalaNaData(sala.trim(), TurmaSituacao.ativas(), data, inicio, fim, ignoreAulaId)) {
            throw new BusinessRuleException(String.format("A sala '%s' já está ocupada por outra aula nesta data e horário.", sala.trim()));
        }
    }
}
