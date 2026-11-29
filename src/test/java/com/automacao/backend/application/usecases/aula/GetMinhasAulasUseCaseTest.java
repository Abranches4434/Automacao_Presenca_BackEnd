package com.automacao.backend.application.usecases.aula;

import com.automacao.backend.application.infrastructure.security.CurrentUser;
import com.automacao.backend.application.usecases.grade.GetMinhaGradeSemanalUseCase.Perfil;
import com.automacao.backend.domain.Aula;
import com.automacao.backend.domain.Disciplina;
import com.automacao.backend.domain.Matricula;
import com.automacao.backend.domain.Presenca;
import com.automacao.backend.domain.Turma;
import com.automacao.backend.domain.enums.AulaStatus;
import com.automacao.backend.domain.enums.MatriculaSituacao;
import com.automacao.backend.domain.enums.PresencaOrigem;
import com.automacao.backend.domain.enums.PresencaSituacao;
import com.automacao.backend.domain.repository.AulaRepository;
import com.automacao.backend.domain.repository.MatriculaRepository;
import com.automacao.backend.domain.repository.PresencaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMinhasAulasUseCaseTest {

    @Mock private AulaRepository aulaRepository;
    @Mock private MatriculaRepository matriculaRepository;
    @Mock private PresencaRepository presencaRepository;
    @Mock private CurrentUser currentUser;

    private final Clock clock = Clock.fixed(Instant.parse("2026-03-16T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void devePreencherMinhaPresencaParaEstudante() {
        UUID estudanteId = UUID.randomUUID();
        Matricula matricula = matricula(estudanteId);
        Aula aula = aula(matricula);
        LocalDateTime registradaEm = LocalDateTime.of(2026, 3, 16, 18, 3, 12);

        when(currentUser.estudanteId()).thenReturn(Optional.of(estudanteId));
        when(currentUser.professorId()).thenReturn(Optional.empty());
        when(aulaRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Aula>>any(), any(Sort.class)))
            .thenReturn(List.of(aula));
        when(matriculaRepository.findByEstudanteIdAndSituacaoIn(
            org.mockito.ArgumentMatchers.eq(estudanteId), anyCollection()))
            .thenReturn(List.of(matricula));
        when(presencaRepository.findByMatriculaIdInAndAulaIdIn(anyCollection(), anyCollection()))
            .thenReturn(List.of(presenca(matricula, aula, registradaEm)));

        var resposta = useCase().execute(LocalDate.of(2026, 3, 16), null).get(0);

        assertEquals(PresencaSituacao.PRESENTE, resposta.minhaPresenca().situacao());
        assertEquals(registradaEm, resposta.minhaPresenca().registradaEm());
    }

    @Test
    void naoDevePreencherMinhaPresencaParaProfessor() {
        UUID professorId = UUID.randomUUID();
        Matricula matricula = matricula(UUID.randomUUID());
        Aula aula = aula(matricula);

        when(currentUser.estudanteId()).thenReturn(Optional.of(UUID.randomUUID()));
        when(currentUser.professorId()).thenReturn(Optional.of(professorId));
        when(aulaRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Aula>>any(), any(Sort.class)))
            .thenReturn(List.of(aula));

        var resposta = useCase().execute(LocalDate.of(2026, 3, 16), Perfil.PROFESSOR).get(0);

        assertNull(resposta.minhaPresenca());
        verify(matriculaRepository, never()).findByEstudanteIdAndSituacaoIn(any(), any(Collection.class));
        verify(presencaRepository, never()).findByMatriculaIdInAndAulaIdIn(anyCollection(), anyCollection());
    }

    private GetMinhasAulasUseCase useCase() {
        return new GetMinhasAulasUseCase(aulaRepository, matriculaRepository, presencaRepository, currentUser, clock);
    }

    private Matricula matricula(UUID estudanteId) {
        Disciplina disciplina = new Disciplina();
        disciplina.setId(UUID.randomUUID());
        disciplina.setNome("Tecnologia de Comunicação de Dados");

        Turma turma = new Turma();
        turma.setId(UUID.randomUUID());
        turma.setCodigo("T01");
        turma.setDisciplina(disciplina);

        Matricula matricula = new Matricula();
        matricula.setId(UUID.randomUUID());
        matricula.setTurma(turma);
        matricula.setSituacao(MatriculaSituacao.ATIVA);
        return matricula;
    }

    private Aula aula(Matricula matricula) {
        Aula aula = new Aula();
        aula.setId(UUID.randomUUID());
        aula.setTurma(matricula.getTurma());
        aula.setData(LocalDate.of(2026, 3, 16));
        aula.setHoraInicio(LocalTime.of(18, 0));
        aula.setHoraFim(LocalTime.of(18, 40));
        aula.setDuracaoMinutos(40);
        aula.setStatus(AulaStatus.CHAMADA_ABERTA);
        return aula;
    }

    private Presenca presenca(Matricula matricula, Aula aula, LocalDateTime registradaEm) {
        Presenca presenca = new Presenca();
        presenca.setId(UUID.randomUUID());
        presenca.setMatricula(matricula);
        presenca.setAula(aula);
        presenca.setSituacao(PresencaSituacao.PRESENTE);
        presenca.setOrigem(PresencaOrigem.BLE);
        presenca.setRegistradaEm(registradaEm);
        return presenca;
    }
}
