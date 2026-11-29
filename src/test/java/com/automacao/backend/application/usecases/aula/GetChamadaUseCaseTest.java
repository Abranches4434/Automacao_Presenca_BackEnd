package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.infrastructure.exception.BusinessRuleException;
import com.automacao.backend.application.infrastructure.exception.ForbiddenOperationException;
import com.automacao.backend.application.infrastructure.exception.NotFoundException;
import com.automacao.backend.application.infrastructure.security.policy.TurmaAccessPolicy;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.repository.AulaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetChamadaUseCaseTest {

    @Mock private AulaRepository aulaRepository;
    @Mock private TurmaAccessPolicy turmaAccessPolicy;

    private final Clock clock = Clock.fixed(Instant.parse("2026-03-16T18:05:00Z"), ZoneOffset.UTC);

    @Test
    void deveDevolverCodigoExpiracaoDaChamadaAberta() {
        UUID aulaId = UUID.randomUUID();
        LocalDateTime expiraEm = LocalDateTime.of(2026, 3, 16, 18, 15);
        when(aulaRepository.findById(aulaId)).thenReturn(Optional.of(aula(AulaStatus.CHAMADA_ABERTA, "A1B2C3", expiraEm)));

        var resposta = useCase().execute(aulaId);

        assertEquals("A1B2C3", resposta.codigo());
        assertEquals(expiraEm, resposta.expiraEm());
    }

    @Test
    void deveRejeitarChamadaVencida() {
        UUID aulaId = UUID.randomUUID();
        when(aulaRepository.findById(aulaId)).thenReturn(Optional.of(aula(
            AulaStatus.CHAMADA_ABERTA, "A1B2C3", LocalDateTime.of(2026, 3, 16, 18, 0))));

        assertThrows(BusinessRuleException.class, () -> useCase().execute(aulaId));
    }

    @Test
    void deveRejeitarAulaSemChamadaAberta() {
        UUID aulaId = UUID.randomUUID();
        when(aulaRepository.findById(aulaId)).thenReturn(Optional.of(aula(
            AulaStatus.AGENDADA, null, null)));

        assertThrows(BusinessRuleException.class, () -> useCase().execute(aulaId));
    }

    @Test
    void devePropagarNegacaoDePosseDaTurma() {
        UUID aulaId = UUID.randomUUID();
        when(aulaRepository.findById(aulaId)).thenReturn(Optional.of(aula(
            AulaStatus.CHAMADA_ABERTA, "A1B2C3", LocalDateTime.of(2026, 3, 16, 18, 15))));
        doThrow(new ForbiddenOperationException("Negado"))
            .when(turmaAccessPolicy).assertProfessorDaTurma(any(Turma.class));

        assertThrows(ForbiddenOperationException.class, () -> useCase().execute(aulaId));
    }

    @Test
    void deveLancarNotFoundParaAulaInexistente() {
        UUID aulaId = UUID.randomUUID();
        when(aulaRepository.findById(aulaId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> useCase().execute(aulaId));
    }

    private GetChamadaUseCase useCase() {
        return new GetChamadaUseCase(aulaRepository, turmaAccessPolicy, clock);
    }

    private Aula aula(AulaStatus status, String codigo, LocalDateTime expiraEm) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(new Turma());
        aula.setStatus(status);
        aula.setCodigoChamada(codigo);
        aula.setChamadaExpiraEm(expiraEm);
        return aula;
    }
}
