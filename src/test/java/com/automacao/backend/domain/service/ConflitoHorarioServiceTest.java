package com.automacao.backend.domain.service;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.domain.repository.HorarioAulaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConflitoHorarioServiceTest {

    @Mock
    private HorarioAulaRepository horarioAulaRepository;

    private ConflitoHorarioService service;

    @BeforeEach
    void setUp() {
        service = new ConflitoHorarioService(horarioAulaRepository);
    }

    @Test
    void deveRejeitarQuandoHoraFimNaoForPosterior() {
        UUID turmaId = UUID.randomUUID();
        UUID profId = UUID.randomUUID();
        UUID periodoId = UUID.randomUUID();

        assertThrows(BusinessRuleException.class, () ->
            service.validarConflitos(turmaId, profId, periodoId, DayOfWeek.MONDAY,
                LocalTime.of(19, 0), LocalTime.of(18, 0), "Sala 101", null));
    }

    @Test
    void deveRejeitarQuandoHouverSobreposicaoNaMesmaTurma() {
        UUID turmaId = UUID.randomUUID();
        UUID profId = UUID.randomUUID();
        UUID periodoId = UUID.randomUUID();

        when(horarioAulaRepository.existsSobreposicaoNaTurma(eq(turmaId), eq(DayOfWeek.MONDAY), any(), any(), eq(null)))
            .thenReturn(true);

        assertThrows(BusinessRuleException.class, () ->
            service.validarConflitos(turmaId, profId, periodoId, DayOfWeek.MONDAY,
                LocalTime.of(18, 0), LocalTime.of(19, 0), "Sala 101", null));
    }

    @Test
    void deveRejeitarQuandoHouverConflitoDoProfessorNoPeriodo() {
        UUID turmaId = UUID.randomUUID();
        UUID profId = UUID.randomUUID();
        UUID periodoId = UUID.randomUUID();

        when(horarioAulaRepository.existsSobreposicaoNaTurma(any(), any(), any(), any(), any())).thenReturn(false);
        when(horarioAulaRepository.existsConflitoProfessor(eq(profId), eq(periodoId), any(), eq(DayOfWeek.MONDAY), any(), any(), eq(turmaId), eq(null)))
            .thenReturn(true);

        assertThrows(BusinessRuleException.class, () ->
            service.validarConflitos(turmaId, profId, periodoId, DayOfWeek.MONDAY,
                LocalTime.of(18, 0), LocalTime.of(19, 0), "Sala 101", null));
    }

    @Test
    void devePermitirQuandoNaoHouverNenhumConflito() {
        UUID turmaId = UUID.randomUUID();
        UUID profId = UUID.randomUUID();
        UUID periodoId = UUID.randomUUID();

        when(horarioAulaRepository.existsSobreposicaoNaTurma(any(), any(), any(), any(), any())).thenReturn(false);
        when(horarioAulaRepository.existsConflitoProfessor(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(false);
        when(horarioAulaRepository.existsConflitoSala(any(), any(), any(), any(), any(), any(), any())).thenReturn(false);

        assertDoesNotThrow(() ->
            service.validarConflitos(turmaId, profId, periodoId, DayOfWeek.MONDAY,
                LocalTime.of(18, 0), LocalTime.of(18, 40), "Sala 101", null));
    }
}
